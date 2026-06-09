package com.naotou.knowledge.task;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.naotou.knowledge.entity.Document;
import com.naotou.knowledge.entity.KnowledgeBase;
import com.naotou.knowledge.mapper.DocumentMapper;
import com.naotou.knowledge.mapper.KnowledgeBaseMapper;
import com.naotou.knowledge.service.EmbeddingService;
import com.naotou.knowledge.service.GitSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SyncTask {

    private final KnowledgeBaseMapper kbMapper;
    private final DocumentMapper documentMapper;
    private final EmbeddingService embeddingService;
    private final GitSyncService gitSyncService;
    private final ObjectMapper objectMapper;

    public void executeSync(KnowledgeBase kb) {
        log.info("开始执行同步任务: kbId={}, name={}, type={}", kb.getId(), kb.getName(), kb.getType());
        LocalDateTime now = LocalDateTime.now();
        int totalChunks;

        try {
            if ("CODE".equalsIgnoreCase(kb.getType())) {
                totalChunks = syncCodeType(kb);
            } else {
                totalChunks = syncDocumentType(kb, now);
            }
        } catch (Exception e) {
            log.error("同步任务执行失败: kbId={}", kb.getId(), e);
            throw e;
        }

        kb.setChunkCount(totalChunks);
        kb.setLastSyncAt(now);
        kb.setUpdatedAt(now);
        kbMapper.updateById(kb);
        log.info("同步任务完成: kbId={}, name={}, totalChunks={}", kb.getId(), kb.getName(), totalChunks);
    }

    /**
     * 同步代码类型知识库
     * 克隆/拉取仓库到 knowledgeGit 目录，持久保留，直接向量化（不创建 Document 记录）
     */
    private int syncCodeType(KnowledgeBase kb) {
        String configJson = kb.getConfigJson();
        if (configJson == null || configJson.isBlank()) {
            log.warn("知识库未配置configJson, 跳过同步: kbId={}", kb.getId());
            return 0;
        }

        try {
            Map<String, Object> config = objectMapper.readValue(configJson, new TypeReference<>() {});
            String repoUrl = (String) config.get("git_url");
            String accessToken = (String) config.get("access_token");
            String branch = (String) config.getOrDefault("branch", "master");

            if (repoUrl == null || repoUrl.isBlank()) {
                log.warn("配置中未指定git_url, 跳过同步: kbId={}", kb.getId());
                return 0;
            }

            // 持久化克隆（不删除），使用 kbId 为目录名
            List<GitSyncService.GitFileInfo> files = gitSyncService.cloneOrPull(
                    repoUrl, accessToken, branch, kb.getId());
            log.info("代码仓库扫描完成: kbId={}, fileCount={}", kb.getId(), files.size());

            // 删除该 KB 下所有旧向量
            embeddingService.deleteKbChunks(kb.getId());

            // 直接读取本地仓库文件进行向量化
            Path repoPath = gitSyncService.getRepoPath(kb.getId());
            int totalChunks = 0;
            for (GitSyncService.GitFileInfo file : files) {
                try {
                    Path filePath = repoPath.resolve(file.path());
                    int chunks = embeddingService.embedCodeFile(kb.getId(), file.path(), filePath.toString());
                    totalChunks += chunks;
                } catch (Exception e) {
                    log.error("代码文件向量化失败: kbId={}, path={}", kb.getId(), file.path(), e);
                }
            }

            return totalChunks;
        } catch (Exception e) {
            log.error("代码类型同步失败: kbId={}", kb.getId(), e);
            throw new RuntimeException("代码同步失败: " + e.getMessage(), e);
        }
    }

    /**
     * 同步文档类型知识库
     */
    private int syncDocumentType(KnowledgeBase kb, LocalDateTime now) {
        List<Document> docs = documentMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Document>()
                        .eq(Document::getKbId, kb.getId())
        );

        log.info("开始同步文档: kbId={}, docCount={}", kb.getId(), docs.size());

        int totalChunks = 0;
        for (Document doc : docs) {
            try {
                if (doc.getChunkCount() > 0) {
                    embeddingService.deleteDocumentChunks(doc.getId());
                }
                if (doc.getSourceUrl() != null && !doc.getSourceUrl().isBlank()) {
                    int chunks = embeddingService.embedDocument(doc.getId(), kb.getId(), doc.getSourceUrl());
                    doc.setChunkCount(chunks);
                    totalChunks += chunks;
                } else {
                    doc.setChunkCount(0);
                }
                doc.setUpdatedAt(now);
                documentMapper.updateById(doc);
            } catch (Exception e) {
                log.error("文档同步失败: docId={}, title={}", doc.getId(), doc.getTitle(), e);
            }
        }
        return totalChunks;
    }
}