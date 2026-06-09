package com.naotou.knowledge.service;

import com.naotou.common.dto.ChunkResult;

import java.util.List;

/**
 * 嵌入与搜索服务
 */
public interface EmbeddingService {

    /**
     * 读取文件、分块、向量化并存储（文档类型）
     */
    int embedDocument(Long documentId, Long kbId, String sourceUrl);

    /**
     * 代码文件向量化（元数据用 kbId + filePath，不依赖 documentId）
     */
    int embedCodeFile(Long kbId, String filePath, String sourceUrl);

    /**
     * 删除文档的所有向量块
     */
    void deleteDocumentChunks(Long documentId);

    /**
     * 删除知识库下所有向量块（代码类型）
     */
    void deleteKbChunks(Long kbId);

    /**
     * 语义搜索
     */
    List<ChunkResult> search(String query, Long kbId, int topK);
}