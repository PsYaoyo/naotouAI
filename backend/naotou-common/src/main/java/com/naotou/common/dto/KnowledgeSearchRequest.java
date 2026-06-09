package com.naotou.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 知识库搜索请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeSearchRequest {
    private String query;
    private Long kbId;
    private Integer topK;
}