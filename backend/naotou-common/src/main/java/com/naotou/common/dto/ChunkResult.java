package com.naotou.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文档块搜索结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChunkResult {
    private Long chunkId;
    private Long documentId;
    private Long kbId;
    private String content;
    private Double score;
    private String documentTitle;
}