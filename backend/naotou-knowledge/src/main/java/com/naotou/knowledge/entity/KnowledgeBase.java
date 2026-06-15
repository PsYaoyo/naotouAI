package com.naotou.knowledge.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("naotou_knowledge_base")
public class KnowledgeBase {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String type;

    private String description;

    private String configJson;

    private Integer syncInterval;

    private LocalDateTime lastSyncAt;

    private Integer chunkCount;

    @TableField(exist = false)
    private Integer documentCount;

    @TableField(exist = false)
    private Boolean syncing;

    private Integer status;

    private Long createdBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}