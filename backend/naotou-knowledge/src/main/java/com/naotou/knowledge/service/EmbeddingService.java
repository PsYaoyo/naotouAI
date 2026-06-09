package com.naotou.knowledge.service;

import com.naotou.common.dto.ChunkResult;

import java.util.List;

/**
 * 嵌入与搜索服务
 */
public interface EmbeddingService {

    /**
     * 读取文件、分块、向量化并存储
     * @param documentId 文档ID
     * @param kbId 知识库ID
     * @param sourceUrl 文件本地路径
     * @return 生成的向量块数
     */
    int embedDocument(Long documentId, Long kbId, String sourceUrl);

    /**
     * 删除文档的所有向量块
     */
    void deleteDocumentChunks(Long documentId);

    /**
     * 语义搜索
     */
    List<ChunkResult> search(String query, Long kbId, int topK);
}