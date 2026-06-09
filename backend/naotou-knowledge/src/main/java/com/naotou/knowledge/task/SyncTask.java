package com.naotou.knowledge.task;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.naotou.knowledge.entity.Document;
import com.naotou.knowledge.entity.KnowledgeBase;
import com.naotou.knowledge.mapper.DocumentMapper;
import com.naotou.knowledge.mapper.KnowledgeBaseMapper;
import com.naotou.knowledge.service.DocumentParserService;
import com.naotou.knowledge.service.EmbeddingService;
import com.naotou.knowledge.service.GitSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * 同步任务执行器
 * 负责解析知识库内容、文档向量化、更新同步状态
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SyncTask {

    private final KnowledgeBaseMapper kbMapper;
    private final DocumentMapper documentMapper;
    private final DocumentParserService documentParserService;
    private final EmbeddingService embeddingService;
    private final GitSyncService gitSyncService;
    private final ObjectMapper objectMapper;

    /**
     * 执行知识库全量同步
     */
    public void executeSync(KnowledgeBase kb) {
        log.info("开始执行同步任务: kbId={}, name={}, type={}", kb.getId(), kb.getName(), kb.getType());

        LocalDateTime now = LocalDateTime.now();
        int totalChunks = 0;

        try {
            if ("CODE".equalsIgnoreCase(kb.getType())) {
                totalChunks = syncCodeType(kb, now);
            } else {
                totalChunks = syncDocumentType(kb, now);
            }
        } catch (Exception e) {
            log.error("同步任务执行失败: kbId={}", kb.getId(), e);
            throw e;
        }

        // 更新知识库的chunkCount和最后同步时间
        kb.setChunkCount(totalChunks);
        kb.setLastSyncAt(now);
        kb.setUpdatedAt(now);
        kbMapper.updateById(kb);

        log.info("同步任务完成: kbId={}, name={}, totalChunks={}", kb.getId(), kb.getName(), totalChunks);
    }

    /**
     * 同步代码类型知识库
     * 从配置中解析Git仓库URL, 克隆仓库, 解析每个代码文件, 向量化
     */
    private int syncCodeType(KnowledgeBase kb, LocalDateTime now) {
        String configJson = kb.getConfigJson();
        if (configJson == null || configJson.isBlank()) {
            log.warn("知识库未配置configJson, 跳过同步: kbId={}", kb.getId());
            return 0;
        }

        try {
            Map<String, Object> config = objectMapper.readValue(configJson,
                    new TypeReference<Map<String, Object>>() {});
            String repoUrl = (String) config.get("git_url");
            String accessToken = (String) config.get("access_token");
            String branch = (String) config.getOrDefault("branch", "master");

            if (repoUrl == null || repoUrl.isBlank()) {
                log.warn("配置中未指定git_url, 跳过同步: kbId={}", kb.getId());
                return 0;
            }

            // 使用GitSyncService克隆并获取所有代码文件
            List<GitSyncService.GitFileInfo> files = gitSyncService.cloneAndListFiles(repoUrl, accessToken, branch);
            log.info("代码仓库扫描完成: kbId={}, fileCount={}", kb.getId(), files.size());

            // 删除该知识库下之前的文档和向量
            List<Document> existingDocs = documentMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Document>()
                            .eq(Document::getKbId, kb.getId())
            );
            for (Document doc : existingDocs) {
                if (doc.getChunkCount() > 0) {
                    embeddingService.deleteDocumentChunks(doc.getId());
                }
                documentMapper.deleteById(doc.getId());
            }

            int totalChunks = 0;
            for (GitSyncService.GitFileInfo file : files) {
                // 为每个代码文件创建文档记录
                Document doc = new Document();
                doc.setKbId(kb.getId());
                doc.setTitle(file.path());
                doc.setSourceType("GIT");
                doc.setSourceUrl(repoUrl + "/" + file.path());
                doc.setFileType(getFileType(file.path()));
                doc.setStatus(1);
                doc.setChunkCount(0);
                documentMapper.insert(doc);

                try {
                    // 将代码内容写入临时文件，再用 Tika 解析+向量化
                    Path tmpFile = Files.createTempFile("naotou-code-", file.path().replace('/', '-'));
                    Files.writeString(tmpFile, file.content());
                    int chunks = embeddingService.embedDocument(doc.getId(), kb.getId(), tmpFile.toString());
                    Files.deleteIfExists(tmpFile);
                    doc.setChunkCount(chunks);
                    doc.setUpdatedAt(now);
                    documentMapper.updateById(doc);
                    totalChunks += chunks;
                } catch (Exception e) {
                    log.error("代码文件向量化失败: docId={}, path={}", doc.getId(), file.path(), e);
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
     * 遍历已关联的文档, 逐个解析并向量化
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
                // 先删除旧向量
                if (doc.getChunkCount() > 0) {
                    embeddingService.deleteDocumentChunks(doc.getId());
                }

                // 直接基于文件路径进行分块+向量化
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

    /**
     * 根据文件扩展名判断文件类型
     */
    private String getFileType(String path) {
        if (path == null) return "unknown";
        String lower = path.toLowerCase();
        if (lower.endsWith(".java")) return "java";
        if (lower.endsWith(".py")) return "python";
        if (lower.endsWith(".js") || lower.endsWith(".jsx")) return "javascript";
        if (lower.endsWith(".ts") || lower.endsWith(".tsx")) return "typescript";
        if (lower.endsWith(".go")) return "go";
        if (lower.endsWith(".rs")) return "rust";
        if (lower.endsWith(".cpp") || lower.endsWith(".c") || lower.endsWith(".h") || lower.endsWith(".hpp")) return "c/c++";
        if (lower.endsWith(".vue")) return "vue";
        if (lower.endsWith(".sql")) return "sql";
        if (lower.endsWith(".yaml") || lower.endsWith(".yml")) return "yaml";
        if (lower.endsWith(".json")) return "json";
        if (lower.endsWith(".xml")) return "xml";
        if (lower.endsWith(".sh") || lower.endsWith(".bash")) return "shell";
        if (lower.endsWith(".md")) return "markdown";
        return "code";
    }
}