package com.naotou.chat.service.impl;

import com.naotou.chat.client.KnowledgeSearchClient;
import com.naotou.chat.entity.Conversation;
import com.naotou.chat.entity.Message;
import com.naotou.chat.mapper.ConversationMapper;
import com.naotou.chat.mapper.MessageMapper;
import com.naotou.chat.service.ChatService;
import com.naotou.chat.service.ConversationService;
import com.naotou.chat.tool.ToolRegistry;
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
@RequiredArgsConstructor// 自动注入 lombok生成final字段的构造函数
public class ChatServiceImpl implements ChatService {

    private final ChatClient chatClient;
    private final ConversationService conversationService;
    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;
    private final KnowledgeSearchClient knowledgeSearchClient;
    private final ObjectMapper objectMapper;
    private final ToolRegistry toolRegistry;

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

        // 3. 检索知识库（RAG）— WebClient 非阻塞
        Mono<List<ChunkResult>> chunksMono = Flux.fromIterable(
                        request.getKbIds() != null ? request.getKbIds() : List.<Long>of())
                .flatMap(kbId -> knowledgeSearchClient.search(
                        request.getContent(), kbId, KnowledgeConstants.DEFAULT_SEARCH_TOP_K, userId))
                .filter(r -> r != null && r.getData() != null)
                .flatMap(r -> Flux.fromIterable(r.getData()))
                .collectList()
                .defaultIfEmpty(Collections.emptyList());

        // 4-5. 构建Prompt + 流式调用LLM（用 chunksMono 结果）
        final Long finalConversationId = conversationId;
        return chunksMono.flatMapMany(chunks -> {
            List<org.springframework.ai.chat.messages.Message> messages = new ArrayList<>();
            String prompt = """
                    你是一个企业知识问答助手，名叫"挠头AI"。
                    请根据以下规则回答用户问题：\n
                    1. 如果提供了参考资料，请基于参考资料回答\n
                    2. 如果参考资料不足以回答问题，请如实说明\n
                    3. 回答要专业、准确、简洁\n
                    4. 使用Markdown格式组织回答\n
                    """;
            StringBuilder systemPrompt = new StringBuilder(prompt);
            systemPrompt.append(toolRegistry.getToolsPrompt());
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
            List<Message> history = conversationService.getMessages(finalConversationId, null, 10);
            for (Message msg : history) {
                if ("user".equals(msg.getRole())) messages.add(new UserMessage(msg.getContent()));
                else if ("assistant".equals(msg.getRole())) messages.add(new AssistantMessage(msg.getContent()));
            }
            messages.add(new UserMessage(request.getContent()));

            StringBuilder fullResponse = new StringBuilder();
            String metaJson = serializeChunks(chunks);
            return chatClient.prompt(new Prompt(messages)).stream().chatResponse()
                    .map(ChatResponse::getResults)
                    .map(results -> {
                        if (results == null || results.isEmpty()) return "";
                        var output = results.get(0).getOutput();
                        if (output == null) return "";
                        String content = output.getContent();
                        if (content == null) return "";
                        fullResponse.append(content);
                        return content;
                    })
                    .doOnComplete(() -> {
                        String c = toolRegistry.processToolCalls(fullResponse.toString());
                        if (!c.isEmpty()) {
                            Message m = new Message();
                            m.setConversationId(finalConversationId);
                            m.setRole("assistant");
                            m.setContent(c);
                            m.setMetadataJson(metaJson);
                            messageMapper.insert(m);
                        }
                    })
                    .doOnError(error -> {
                        String c = fullResponse.toString();
                        if (!c.isEmpty()) {
                            Message m = new Message();
                            m.setConversationId(finalConversationId);
                            m.setRole("assistant");
                            m.setContent(c + "\n\n[回复中断]");
                            m.setMetadataJson(metaJson);
                            messageMapper.insert(m);
                        }
                        log.error("流式对话异常", error);
                    });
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