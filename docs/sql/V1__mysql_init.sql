-- ============================================================
-- 挠头用AI - MySQL 初始化脚本
-- 数据库: naotou
-- ============================================================

CREATE DATABASE IF NOT EXISTS naotou DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE naotou;

-- -----------------------------------------------------------
-- 用户表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS naotou_user (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(64) NOT NULL UNIQUE COMMENT '用户名',
    password        VARCHAR(256) COMMENT 'BCrypt密码哈希',
    name            VARCHAR(64)  COMMENT '姓名',
    avatar_url      VARCHAR(512) COMMENT '头像URL',
    email           VARCHAR(128) COMMENT '邮箱',
    department      VARCHAR(256) COMMENT '部门',
    status          TINYINT DEFAULT 1 COMMENT '1=正常 0=禁用',
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- -----------------------------------------------------------
-- 会话表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS naotou_conversation (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    title           VARCHAR(256) DEFAULT '新对话',
    kb_ids          VARCHAR(512) COMMENT '关联知识库ID列表，JSON数组',
    model           VARCHAR(64) DEFAULT 'default',
    status          TINYINT DEFAULT 1 COMMENT '1=活跃 0=归档',
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话表';

-- -----------------------------------------------------------
-- 消息表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS naotou_message (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    role            VARCHAR(16) NOT NULL COMMENT 'user / assistant / system',
    content         TEXT NOT NULL,
    token_count     INT DEFAULT 0,
    metadata_json   JSON COMMENT '引用的文档chunk来源等',
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_conv_id (conversation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息表';

-- -----------------------------------------------------------
-- 知识库表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS naotou_knowledge_base (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(128) NOT NULL,
    type            VARCHAR(32) NOT NULL COMMENT 'CODE / DOCUMENT',
    description     VARCHAR(512),
    config_json     JSON NOT NULL COMMENT 'git_url, access_token, yuque_space_id等',
    sync_interval   INT DEFAULT 0 COMMENT '定时同步间隔分钟数，0=不自动同步',
    last_sync_at    DATETIME,
    chunk_count     INT DEFAULT 0,
    status          TINYINT DEFAULT 1 COMMENT '1=正常 0=禁用',
    created_by      BIGINT,
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_type (type),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库表';

-- -----------------------------------------------------------
-- 文档表
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS naotou_document (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    kb_id           BIGINT NOT NULL,
    title           VARCHAR(256) NOT NULL,
    source_type     VARCHAR(32) NOT NULL COMMENT 'FILE / YUQUE / TENCENT_DOC / GIT',
    source_url      VARCHAR(1024) COMMENT '原始URL或文件存储路径',
    file_type       VARCHAR(16),
    file_size       BIGINT DEFAULT 0,
    chunk_count     INT DEFAULT 0,
    status          TINYINT DEFAULT 1 COMMENT '1=正常 0=已删除',
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_kb_id (kb_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档表';