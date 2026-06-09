package com.naotou.chat.service;

import com.naotou.chat.entity.Conversation;
import com.naotou.chat.entity.Message;
import com.naotou.common.dto.ChatRequest;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import reactor.core.publisher.Flux;

/**
 * 聊天服务接口
 */
public interface ChatService {

    /**
     * 流式对话
     */
    Flux<String> chat(ChatRequest request, Long userId);

    /**
     * 发送消息（非流式，内部调用）
     */
    Message sendMessage(Long conversationId, String role, String content);
}