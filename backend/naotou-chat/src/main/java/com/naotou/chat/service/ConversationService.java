package com.naotou.chat.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.naotou.chat.entity.Conversation;
import com.naotou.chat.entity.Message;

import java.util.List;

/**
 * 会话服务接口
 */
public interface ConversationService {

    Page<Conversation> listConversations(Long userId, int page, int size, String keyword);

    Conversation createConversation(Long userId, String title, String kbIds, String model);

    Conversation getConversation(Long id, Long userId);

    void deleteConversation(Long id, Long userId);

    List<Message> getMessages(Long conversationId, Long beforeId, int size);

    void updateTitle(Long conversationId, String title, Long userId);
}