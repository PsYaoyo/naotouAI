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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ConversationService conversationService;

    @GetMapping("/api/conversations")
    public R<Page<Conversation>> listConversations(
            @RequestHeader(AuthConstants.USER_ID_HEADER) Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        return R.ok(conversationService.listConversations(userId, page, size, keyword));
    }

    @PostMapping("/api/conversations")
    public R<Conversation> createConversation(
            @RequestHeader(AuthConstants.USER_ID_HEADER) Long userId,
            @RequestBody CreateConversationReq req) {
        return R.ok(conversationService.createConversation(userId, req.getTitle(), req.getKbIds(), req.getModel()));
    }

    @GetMapping("/api/conversations/{id}")
    public R<Conversation> getConversation(
            @RequestHeader(AuthConstants.USER_ID_HEADER) Long userId,
            @PathVariable Long id) {
        return R.ok(conversationService.getConversation(id, userId));
    }

    @PutMapping("/api/conversations/{id}")
    public R<Void> updateConversation(
            @RequestHeader(AuthConstants.USER_ID_HEADER) Long userId,
            @PathVariable Long id,
            @RequestBody UpdateConversationReq req) {
        conversationService.updateTitle(id, req.getTitle(), userId);
        return R.ok();
    }
    @DeleteMapping("/api/conversations/{id}")
    public R<Void> deleteConversation(
            @RequestHeader(AuthConstants.USER_ID_HEADER) Long userId,
            @PathVariable Long id) {
        conversationService.deleteConversation(id, userId);
        return R.ok();
    }

    @PostMapping(value = "/api/conversations/{id}/messages", produces = MediaType.APPLICATION_NDJSON_VALUE)
    public Flux<String> sendMessage(
            @RequestHeader(AuthConstants.USER_ID_HEADER) Long userId,
            @PathVariable Long id,
            @RequestBody ChatRequest chatRequest) {
        chatRequest.setConversationId(id);
        return chatService.chat(chatRequest, userId)
                // NDJSON 格式每行一个 JSON: {"t":"token"}
                .map(t -> "{\"t\":" + toJsonStr(t) + "}\n");
    }

    private static String toJsonStr(String s) {
        if (s == null || s.isEmpty()) return "\"\"";
        return "\"" + s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t") + "\"";
    }

    @GetMapping("/api/conversations/{id}/messages")
    public R<List<Message>> getMessages(
            @RequestHeader(AuthConstants.USER_ID_HEADER) Long userId,
            @PathVariable Long id,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(defaultValue = "50") int size) {
        conversationService.getConversation(id, userId);
        return R.ok(conversationService.getMessages(id, beforeId, size));
    }

    @lombok.Data
    static class CreateConversationReq {
        private String title;
        private String kbIds;
        private String model;
    }

    @lombok.Data
    static class UpdateConversationReq {
        private String title;
    }
}