package com.naotou.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.naotou.common.constant.KnowledgeConstants;
import com.naotou.common.exception.BusinessException;
import com.naotou.knowledge.entity.Document;
import com.naotou.knowledge.entity.KnowledgeBase;
import com.naotou.knowledge.mapper.DocumentMapper;
import com.naotou.knowledge.mapper.KnowledgeBaseMapper;
import com.naotou.knowledge.service.EmbeddingService;
import com.naotou.knowledge.service.FileStorageService;
import com.naotou.knowledge.service.GitSyncService;
import com.naotou.knowledge.service.KnowledgeBaseService;
import com.naotou.knowledge.task.SyncTask;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {

    private final KnowledgeBaseMapper kbMapper;
    private final DocumentMapper documentMapper;
    private final EmbeddingService embeddingService;
    private final SyncTask syncTask;
    private final StringRedisTemplate redisTemplate;
    private final FileStorageService fileStorageService;
    private final GitSyncService gitSyncService;

    @Override
    public Page<KnowledgeBase> listKbs(Long userId, String type, String keyword, int page, int size) {
        LambdaQueryWrapper<KnowledgeBase> wrapper = new LambdaQueryWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getCreatedBy, userId)
                .orderByDesc(KnowledgeBase::getUpdatedAt);

        if (type != null && !type.isBlank()) {
            wrapper.eq(KnowledgeBase::getType, type.toUpperCase());
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(KnowledgeBase::getName, keyword);
        }

        Page<KnowledgeBase> result = kbMapper.selectPage(new Page<>(page, size), wrapper);

        // 填充文档数量和同步状态
        for (KnowledgeBase kb : result.getRecords()) {
            Long count = documentMapper.selectCount(
                new LambdaQueryWrapper<Document>().eq(Document::getKbId, kb.getId())
            );
            kb.setDocumentCount(count.intValue());

            // 从 Redis 读取同步状态
            String lockKey = KnowledgeConstants.SYNC_LOCK_PREFIX + kb.getId();
            kb.setSyncing(Boolean.TRUE.equals(redisTemplate.hasKey(lockKey)));
        }

        return result;
    }

    @Override
    public KnowledgeBase getKb(Long id, Long userId) {
        KnowledgeBase kb = kbMapper.selectById(id);
        if (kb == null) {
            throw new BusinessException(404, "知识库不存在");
        }
        checkOwnership(kb, userId);
        return kb;
    }

    @Override
    @Transactional
    public KnowledgeBase createKb(KnowledgeBase kb, Long userId) {
        kb.setCreatedBy(userId);
        kb.setChunkCount(0);
        kb.setStatus(1);
        kbMapper.insert(kb);
        log.info("知识库创建成功: id={}, name={}, type={}", kb.getId(), kb.getName(), kb.getType());
        return kb;
    }

    @Override
    @Transactional
    public KnowledgeBase updateKb(Long id, KnowledgeBase updated, Long userId) {
        KnowledgeBase kb = getKb(id, userId);
        kb.setName(updated.getName());
        kb.setDescription(updated.getDescription());
        kb.setConfigJson(updated.getConfigJson());
        kb.setSyncInterval(updated.getSyncInterval());
        kbMapper.updateById(kb);
        return kb;
    }

    @Override
    @Transactional
    public void deleteKb(Long id, Long userId) {
        KnowledgeBase kb = getKb(id, userId);

        if ("CODE".equalsIgnoreCase(kb.getType())) {
            // 代码类型：删向量 + 删 Git 本地仓库 + 删 KB 记录
            embeddingService.deleteKbChunks(id);
            gitSyncService.deleteRepo(id);
            kbMapper.deleteById(id);
        } else {
            // 文档类型：级联删文档 + 向量 + 本地文件 + KB 记录
            List<Document> docs = getDocuments(id, userId);
            for (Document doc : docs) {
                if (doc.getChunkCount() > 0) {
                    embeddingService.deleteDocumentChunks(doc.getId());
                }
                fileStorageService.deleteByPath(doc.getSourceUrl());
                documentMapper.deleteById(doc.getId());
            }
            kbMapper.deleteById(id);
        }
        log.info("知识库已删除: id={}, name={}, type={}", id, kb.getName(), kb.getType());
    }

    @Override
    @Async
    public void triggerSync(Long kbId, Long userId) {
        KnowledgeBase kb = getKb(kbId, userId);
        // 使用Redis分布式锁防止并发同步
        String lockKey = KnowledgeConstants.SYNC_LOCK_PREFIX + kbId;
        Boolean locked = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", 30, TimeUnit.MINUTES);

        if (!Boolean.TRUE.equals(locked)) {
            log.info("知识库正在同步中，跳过: kbId={}", kbId);
            return;
        }

        try {
            log.info("开始同步知识库: id={}, name={}", kbId, kb.getName());
            syncTask.executeSync(kb);
            log.info("知识库同步完成: id={}, chunkCount={}", kbId, kb.getChunkCount());
        } catch (Exception e) {
            log.error("知识库同步失败: kbId={}", kbId, e);
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    @Override
    public List<Document> getDocuments(Long kbId, Long userId) {
        getKb(kbId, userId); // 验证知识库存在且属于当前用户
        return documentMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getKbId, kbId)
                        .orderByDesc(Document::getCreatedAt)
        );
    }

    @Override
    @Transactional
    public Document addDocument(Long kbId, Document doc, Long userId) {
        KnowledgeBase kb = getKb(kbId, userId); // 验证知识库存在且属于当前用户
        doc.setKbId(kbId);
        doc.setChunkCount(0);
        doc.setStatus(1);
        documentMapper.insert(doc);

        // 添加文档后，清除同步时间标记，表示需要重新同步
        kb.setLastSyncAt(null);
        kbMapper.updateById(kb);

        return doc;
    }

    @Override
    @Transactional
    public void deleteDocument(Long kbId, Long docId, Long userId) {
        getKb(kbId, userId);
        Document doc = documentMapper.selectById(docId);
        if (doc == null || !doc.getKbId().equals(kbId)) {
            throw new BusinessException(404, "文档不存在");
        }
        // 1. 删除向量
        if (doc.getChunkCount() > 0) {
            embeddingService.deleteDocumentChunks(docId);
        }
        // 2. 删除本地文件
        fileStorageService.deleteByPath(doc.getSourceUrl());
        // 3. 物理删除 MySQL 记录
        documentMapper.deleteById(docId);
        log.info("文档已删除: docId={}, title={}", docId, doc.getTitle());
    }

    @Override
    @Transactional
    public void batchDeleteDocuments(Long kbId, List<Long> docIds, Long userId) {
        getKb(kbId, userId);
        for (Long docId : docIds) {
            deleteDocument(kbId, docId, userId);
        }
    }

    /**
     * 检查知识库是否属于当前用户
     */
    private void checkOwnership(KnowledgeBase kb, Long userId) {
        if (kb.getCreatedBy() != null && !kb.getCreatedBy().equals(userId)) {
            throw new BusinessException(403, "无权访问该知识库");
        }
    }
}