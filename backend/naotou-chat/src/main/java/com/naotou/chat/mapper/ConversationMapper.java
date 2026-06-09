package com.naotou.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.naotou.chat.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {
}