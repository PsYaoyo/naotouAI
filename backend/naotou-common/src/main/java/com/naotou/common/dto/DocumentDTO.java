package com.naotou.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 文档DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentDTO {
    private Long id;
    private Long kbId;
    private String title;
    private String sourceType;
    private String sourceUrl;
    private String fileType;
    private Long fileSize;
    private Integer chunkCount;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}