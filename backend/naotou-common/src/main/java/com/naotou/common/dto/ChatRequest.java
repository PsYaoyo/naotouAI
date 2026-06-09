package com.naotou.common.dto;

import lombok.Data;

import java.util.List;

/**
 * 聊天请求
 */
@Data
public class ChatRequest {
    /** 消息内容 */
    private String content;
    /** 会话ID（可选，不传则创建新会话） */
    private Long conversationId;
    /** 关联知识库ID列表 */
    private List<Long> kbIds;
    /** 模型名称 */
    private String model;
    /** 会话标题（新建会话时使用） */
    private String title;
}