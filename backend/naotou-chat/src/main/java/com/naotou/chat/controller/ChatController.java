package com.naotou.chat.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.naotou.chat.entity.Conversation;
import com.naotou.chat.entity.Message;
import com.naotou.chat.service.ChatService;
import com.naotou.chat.service.ConversationService;
import com.naotou.common.constant.AuthConstants;
import com.naotou.common.dto.ChatRequest;
import com.naotou.common.dto.R;
import com.naotou.common.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ConversationService conversationService;

    /**
     * 会话列表
     */
    @GetMapping("/api/conversations")
    public R<Page<Conversation>> listConversations(
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        Long userId = getUserId(request);
        return R.ok(conversationService.listConversations(userId, page, size, keyword));
    }

    /**
     * 创建会话
     */
    @PostMapping("/api/conversations")
    public R<Conversation> createConversation(
            HttpServletRequest request,
            @RequestBody CreateConversationReq req) {
        Long userId = getUserId(request);
        return R.ok(conversationService.createConversation(userId, req.getTitle(), req.getKbIds(), req.getModel()));
    }

    /**
     * 会话详情
     */
    @GetMapping("/api/conversations/{id}")
    public R<Conversation> getConversation(HttpServletRequest request, @PathVariable Long id) {
        Long userId = getUserId(request);
        return R.ok(conversationService.getConversation(id, userId));
    }

    /**
     * 删除会话
     */
    @DeleteMapping("/api/conversations/{id}")
    public R<Void> deleteConversation(HttpServletRequest request, @PathVariable Long id) {
        Long userId = getUserId(request);
        conversationService.deleteConversation(id, userId);
        return R.ok();
    }

    /**
     * 发送消息（SSE流式响应）
     */
    @PostMapping(value = "/api/conversations/{id}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> sendMessage(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody ChatRequest chatRequest) {
        Long userId = getUserId(request);
        chatRequest.setConversationId(id);
        return chatService.chat(chatRequest, userId)
                .map(token -> "data:" + token + "\n\n")
                .concatWithValues("event:DONE\ndata:{\"status\":\"completed\"}\n\n");
    }

    /**
     * 消息历史
     */
    @GetMapping("/api/conversations/{id}/messages")
    public R<List<Message>> getMessages(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(defaultValue = "50") int size) {
        Long userId = getUserId(request);
        // 验证会话归属
        conversationService.getConversation(id, userId);
        return R.ok(conversationService.getMessages(id, beforeId, size));
    }

    private Long getUserId(HttpServletRequest request) {
        String header = request.getHeader(AuthConstants.USER_ID_HEADER);
        if (header == null || header.isBlank() || "null".equals(header)) {
            throw new UnauthorizedException("用户身份无效");
        }
        return Long.parseLong(header);
    }

    @lombok.Data
    static class CreateConversationReq {
        private String title;
        private String kbIds;
        private String model;
    }
}