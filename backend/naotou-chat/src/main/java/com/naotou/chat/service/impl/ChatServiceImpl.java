package com.naotou.chat.service.impl;

import com.naotou.chat.client.KnowledgeFeignClient;
import com.naotou.chat.entity.Conversation;
import com.naotou.chat.entity.Message;
import com.naotou.chat.mapper.ConversationMapper;
import com.naotou.chat.mapper.MessageMapper;
import com.naotou.chat.service.ChatService;
import com.naotou.chat.service.ConversationService;
import com.naotou.common.constant.KnowledgeConstants;
import com.naotou.common.dto.ChatRequest;
import com.naotou.common.dto.ChunkResult;
import com.naotou.common.dto.R;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final ChatClient chatClient;
    private final ConversationService conversationService;
    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;
    private final KnowledgeFeignClient knowledgeFeignClient;
    private final ObjectMapper objectMapper;

    @Override
    public Flux<String> chat(ChatRequest request, Long userId) {
        // 1. 获取或创建会话
        Conversation conversation;
        if (request.getConversationId() != null) {
            conversation = conversationService.getConversation(request.getConversationId(), userId);
        } else {
            String title = request.getTitle() != null ? request.getTitle() : "新对话";
            String kbIds = request.getKbIds() != null
                    ? request.getKbIds().stream().map(String::valueOf).collect(Collectors.joining(","))
                    : null;
            conversation = conversationService.createConversation(userId, title, kbIds, request.getModel());
        }

        Long conversationId = conversation.getId();

        // 2. 保存用户消息
        saveMessage(conversationId, "user", request.getContent());

        // 3. 检索知识库（RAG）
        List<ChunkResult> chunks = Collections.emptyList();
        if (request.getKbIds() != null && !request.getKbIds().isEmpty() && userId != null) {
            chunks = new ArrayList<>();
            for (Long kbId : request.getKbIds()) {
                try {
                    R<List<ChunkResult>> result = knowledgeFeignClient.search(
                            request.getContent(), kbId, KnowledgeConstants.DEFAULT_SEARCH_TOP_K, userId);
                    if (result != null && result.getData() != null) {
                        chunks.addAll(result.getData());
                    }
                } catch (Exception e) {
                    log.warn("知识库搜索失败 kbId={}: {}", kbId, e.getMessage());
                }
            }
        }

        // 4. 构建Prompt
        List<org.springframework.ai.chat.messages.Message> messages = new ArrayList<>();

        // 系统提示词 + RAG上下文
        StringBuilder systemPrompt = new StringBuilder();
        systemPrompt.append("你是一个企业知识问答助手，名叫\"挠头AI\"。");
        systemPrompt.append("请根据以下规则回答用户问题：\n");
        systemPrompt.append("1. 如果提供了参考资料，请基于参考资料回答\n");
        systemPrompt.append("2. 如果参考资料不足以回答问题，请如实说明\n");
        systemPrompt.append("3. 回答要专业、准确、简洁\n");
        systemPrompt.append("4. 使用Markdown格式组织回答\n");

        if (!chunks.isEmpty()) {
            systemPrompt.append("\n---\n## 参考资料\n\n");
            for (int i = 0; i < chunks.size(); i++) {
                ChunkResult chunk = chunks.get(i);
                systemPrompt.append("【参考").append(i + 1).append("】来源：")
                        .append(chunk.getDocumentTitle()).append("\n")
                        .append(chunk.getContent()).append("\n\n");
            }
        }

        messages.add(new SystemMessage(systemPrompt.toString()));

        // 加载最近历史消息（最近10条）
        List<Message> history = conversationService.getMessages(conversationId, null, 10);
        for (Message msg : history) {
            if ("user".equals(msg.getRole())) {
                messages.add(new UserMessage(msg.getContent()));
            } else if ("assistant".equals(msg.getRole())) {
                messages.add(new AssistantMessage(msg.getContent()));
            }
        }

        // 当前用户消息
        messages.add(new UserMessage(request.getContent()));

        Prompt prompt = new Prompt(messages);

        // 5. 流式调用LLM
        StringBuilder fullResponse = new StringBuilder();
        String chunkMetadataJson = serializeChunks(chunks);
        final Long finalConversationId = conversationId;

        return chatClient.prompt(prompt).stream().chatResponse()
                .map(ChatResponse::getResults)
                .map(results -> {
                    if (results.isEmpty()) return "";
                    String content = results.get(0).getOutput().getContent();
                    fullResponse.append(content);
                    return content;
                })
                .doOnComplete(() -> {
                    // 流结束，保存助手消息
                    String content = fullResponse.toString();
                    if (!content.isEmpty()) {
                        Message assistantMsg = new Message();
                        assistantMsg.setConversationId(finalConversationId);
                        assistantMsg.setRole("assistant");
                        assistantMsg.setContent(content);
                        assistantMsg.setMetadataJson(chunkMetadataJson);
                        messageMapper.insert(assistantMsg);
                        log.info("助手消息已保存, conversationId={}, length={}",
                                finalConversationId, content.length());
                    }
                })
                .doOnError(error -> {
                    // 部分保存
                    String content = fullResponse.toString();
                    if (!content.isEmpty()) {
                        Message assistantMsg = new Message();
                        assistantMsg.setConversationId(finalConversationId);
                        assistantMsg.setRole("assistant");
                        assistantMsg.setContent(content + "\n\n[回复中断]");
                        assistantMsg.setMetadataJson(chunkMetadataJson);
                        messageMapper.insert(assistantMsg);
                    }
                    log.error("流式对话异常", error);
                });
    }

    @Override
    @Transactional
    public Message sendMessage(Long conversationId, String role, String content) {
        return saveMessage(conversationId, role, content);
    }

    private Message saveMessage(Long conversationId, String role, String content) {
        Message message = new Message();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);
        message.setTokenCount(estimateTokenCount(content));
        messageMapper.insert(message);
        return message;
    }

    private int estimateTokenCount(String text) {
        if (text == null) return 0;
        // 粗略估算：中文每字约1个token，英文每4字符约1个token
        return text.length();
    }

    private String serializeChunks(List<ChunkResult> chunks) {
        if (chunks == null || chunks.isEmpty()) return null;
        try {
            List<Map<String, Object>> simplified = chunks.stream().map(c -> {
                Map<String, Object> m = new HashMap<>();
                m.put("chunkId", c.getChunkId());
                m.put("documentId", c.getDocumentId());
                m.put("documentTitle", c.getDocumentTitle());
                m.put("score", c.getScore());
                return m;
            }).collect(Collectors.toList());
            return objectMapper.writeValueAsString(simplified);
        } catch (Exception e) {
            return null;
        }
    }
}