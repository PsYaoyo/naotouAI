package com.naotou.knowledge.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.naotou.knowledge.entity.KnowledgeBase;
import com.naotou.knowledge.entity.Document;

import java.util.List;

/**
 * 知识库服务接口
 */
public interface KnowledgeBaseService {

    Page<KnowledgeBase> listKbs(Long userId, String type, String keyword, int page, int size);

    KnowledgeBase getKb(Long id, Long userId);

    KnowledgeBase createKb(KnowledgeBase kb, Long userId);

    KnowledgeBase updateKb(Long id, KnowledgeBase kb, Long userId);

    void deleteKb(Long id, Long userId);

    void triggerSync(Long kbId, Long userId);

    List<Document> getDocuments(Long kbId, Long userId);

    Document addDocument(Long kbId, Document doc, Long userId);

    void deleteDocument(Long kbId, Long docId, Long userId);

    void batchDeleteDocuments(Long kbId, List<Long> docIds, Long userId);
}