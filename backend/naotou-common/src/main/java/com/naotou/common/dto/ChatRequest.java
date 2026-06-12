package com.naotou.common.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import java.util.List;

@Data
public class ChatRequest {
    private String content;
    private Long conversationId;
    /** 支持 kbIds 和 knowledge_base_ids 两种前端字段名 */
    @JsonAlias({"knowledge_base_ids", "knowledgeBaseIds"})
    private List<Long> kbIds;
    private String model;
    private String title;
}