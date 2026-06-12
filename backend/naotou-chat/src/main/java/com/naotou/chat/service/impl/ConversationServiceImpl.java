package com.naotou.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.naotou.chat.entity.Conversation;
import com.naotou.chat.entity.Message;
import com.naotou.chat.mapper.ConversationMapper;
import com.naotou.chat.mapper.MessageMapper;
import com.naotou.chat.service.ConversationService;
import com.naotou.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationMapper conversationMapper;
    private final MessageMapper messageMapper;

    @Override
    public Page<Conversation> listConversations(Long userId, int page, int size, String keyword) {
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getUserId, userId)
                .orderByDesc(Conversation::getUpdatedAt);

        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Conversation::getTitle, keyword);
        }

        return conversationMapper.selectPage(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional
    public Conversation createConversation(Long userId, String title, String kbIds, String model) {
        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setTitle(title != null ? title : "新对话");
        conversation.setKbIds(kbIds);
        conversation.setModel(model != null ? model : "default");
        conversation.setStatus(1);
        conversationMapper.insert(conversation);
        return conversation;
    }

    @Override
    public Conversation getConversation(Long id, Long userId) {
        Conversation conversation = conversationMapper.selectById(id);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BusinessException(404, "会话不存在");
        }
        return conversation;
    }

    @Override
    @Transactional
    public void deleteConversation(Long id, Long userId) {
        getConversation(id, userId);
        // 删除该会话下所有消息
        messageMapper.delete(new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, id));
        // 物理删除会话
        conversationMapper.deleteById(id);
        log.info("会话已删除: id={}", id);
    }

    @Override
    public List<Message> getMessages(Long conversationId, Long beforeId, int size) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .orderByAsc(Message::getCreatedAt);

        if (beforeId != null) {
            wrapper.lt(Message::getId, beforeId);
        }

        // 取最近的消息
        wrapper.last("LIMIT " + size);
        return messageMapper.selectList(wrapper);
    }

    @Override
    public void updateTitle(Long conversationId, String title, Long userId) {
        Conversation conversation = getConversation(conversationId, userId);
        conversation.setTitle(title);
        conversationMapper.updateById(conversation);
    }
}