package com.naotou.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 知识库DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeBaseDTO {
    private Long id;
    private String name;
    private String type;
    private String description;
    private String configJson;
    private Integer syncInterval;
    private LocalDateTime lastSyncAt;
    private Integer chunkCount;
    private Integer status;
    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}