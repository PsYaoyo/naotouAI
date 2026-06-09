-- ============================================================
-- 挠头用AI - PostgreSQL 向量数据库初始化脚本
-- 数据库: naotou_vector
-- ============================================================

-- 启用 pgvector 扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- Spring AI PgVectorStore 默认表（向量维度不固定，由模型决定）
CREATE TABLE IF NOT EXISTS vector_store (
    id          UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    content     TEXT,
    metadata    JSON,
    embedding   vector
);

-- 后续数据量上来后可以创建 IVFFlat 索引加速搜索
-- CREATE INDEX ON vector_store USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100);