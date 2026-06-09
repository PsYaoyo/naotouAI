package com.naotou.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 会话DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConversationDTO {
    private Long id;
    private Long userId;
    private String title;
    private String kbIds;
    private String model;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}