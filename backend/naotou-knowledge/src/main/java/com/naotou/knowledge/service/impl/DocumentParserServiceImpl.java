package com.naotou.knowledge.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.naotou.common.constant.KnowledgeConstants;
import com.naotou.common.exception.BusinessException;
import com.naotou.knowledge.entity.Document;
import com.naotou.knowledge.entity.KnowledgeBase;
import com.naotou.knowledge.mapper.DocumentMapper;
import com.naotou.knowledge.mapper.KnowledgeBaseMapper;
import com.naotou.knowledge.service.DocumentParserService;
import com.naotou.knowledge.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.eclipse.jgit.api.Git;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.*;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentParserServiceImpl implements DocumentParserService {

    private final KnowledgeBaseMapper kbMapper;
    private final DocumentMapper documentMapper;
    private final EmbeddingService embeddingService;
    private final ObjectMapper objectMapper;

    private final Tika tika = new Tika();
    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public String parseContent(String sourceType, String sourceUrl, String configJson) {
        if (sourceType == null || sourceType.isBlank()) {
            throw new BusinessException(400, "来源类型不能为空");
        }
        if (sourceUrl == null || sourceUrl.isBlank()) {
            throw new BusinessException(400, "来源URL不能为空");
        }

        return switch (sourceType.toUpperCase()) {
            case "FILE" -> parseFile(sourceUrl);
            case "GIT" -> parseGitRepo(sourceUrl, configJson);
            case "YUQUE" -> parseYuque(sourceUrl, configJson);
            case "TENCENT_DOC" -> parseTencentDoc(sourceUrl, configJson);
            default -> throw new BusinessException(400, "不支持的来源类型: " + sourceType);
        };
    }

    /**
     * 使用 Apache Tika 解析本地文件
     */
    private String parseFile(String sourceUrl) {
        try {
            Path filePath;
            if (sourceUrl.startsWith("file://")) {
                filePath = Path.of(URI.create(sourceUrl));
            } else if (sourceUrl.startsWith("http://") || sourceUrl.startsWith("https://")) {
                // 下载远程文件到临时目录后解析
                Path tempFile = Files.createTempFile("naotou-parse-", ".tmp");
                try (InputStream in = new URL(sourceUrl).openStream()) {
                    Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
                }
                filePath = tempFile;
            } else {
                filePath = Path.of(sourceUrl);
            }

            try (InputStream inputStream = Files.newInputStream(filePath)) {
                String content = tika.parseToString(inputStream);
                log.info("文件解析成功: path={}, size={}", sourceUrl, content.length());
                return content;
            }
        } catch (Exception e) {
            log.error("文件解析失败: {}", sourceUrl, e);
            throw new BusinessException(500, "文件解析失败: " + e.getMessage());
        }
    }

    /**
     * 使用 JGit 克隆并解析 Git 仓库中的代码文件
     */
    private String parseGitRepo(String repoUrl, String configJson) {
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("naotou-git-");
            log.info("开始克隆仓库: {} -> {}", repoUrl, tempDir);

            try (Git git = Git.cloneRepository()
                    .setURI(repoUrl)
                    .setDirectory(tempDir.toFile())
                    .setDepth(1)
                    .call()) {
                log.info("仓库克隆成功: {}", repoUrl);
            }

            // 遍历仓库中的所有代码文件
            StringBuilder contentBuilder = new StringBuilder();
            Path finalTempDir = tempDir;
            Files.walk(tempDir)
                    .filter(Files::isRegularFile)
                    .filter(path -> {
                        String fileName = path.getFileName().toString().toLowerCase();
                        for (String ext : KnowledgeConstants.CODE_EXTENSIONS) {
                            if (fileName.endsWith(ext)) {
                                return true;
                            }
                        }
                        return false;
                    })
                    .forEach(path -> {
                        try {
                            String fileContent = Files.readString(path, StandardCharsets.UTF_8);
                            String relativePath = finalTempDir.relativize(path).toString();
                            contentBuilder.append("// File: ").append(relativePath).append("\n");
                            contentBuilder.append(fileContent).append("\n\n");
                        } catch (IOException e) {
                            log.warn("读取文件失败: {}", path, e);
                        }
                    });

            String content = contentBuilder.toString();
            log.info("Git仓库解析成功: repoUrl={}, totalSize={}", repoUrl, content.length());
            return content;
        } catch (Exception e) {
            log.error("Git仓库解析失败: {}", repoUrl, e);
            throw new BusinessException(500, "Git仓库解析失败: " + e.getMessage());
        } finally {
            // 清理临时目录
            if (tempDir != null) {
                try {
                    deleteDirectory(tempDir);
                } catch (IOException e) {
                    log.warn("清理临时目录失败: {}", tempDir, e);
                }
            }
        }
    }

    /**
     * 解析语雀文档
     * TODO: 对接语雀开放API (https://www.yuque.com/yuque/developer)
     */
    private String parseYuque(String sourceUrl, String configJson) {
        try {
            // 解析configJson获取语雀配置 (token, namespace等)
            Map<String, Object> config = objectMapper.readValue(configJson,
                    new TypeReference<Map<String, Object>>() {});

            String token = (String) config.getOrDefault("yuqueToken", "");
            if (token.isBlank()) {
                throw new BusinessException(400, "语雀Token未配置");
            }

            // TODO: 调用语雀API获取文档内容
            // GET https://www.yuque.com/api/v2/repos/{namespace}/docs/{slug}
            // Header: X-Auth-Token: {token}
            // 需要解析返回的HTML/Markdown内容

            StringBuilder contentBuilder = new StringBuilder();

            @SuppressWarnings("unchecked")
            List<String> docUrls = (List<String>) config.getOrDefault("yuqueDocUrls", List.of());
            for (String docUrl : docUrls) {
                // TODO: 通过RestTemplate调用语雀API获取每个文档的内容
                // String response = restTemplate.exchange(...)
                // contentBuilder.append(parseYuqueResponse(response));
            }

            // 如果配置了知识库namespace, 则拉取整个知识库
            String namespace = (String) config.get("yuqueNamespace");
            if (namespace != null && !namespace.isBlank()) {
                // TODO: 调用语雀API获取知识库文档列表
                // GET https://www.yuque.com/api/v2/repos/{namespace}/docs
                log.info("语雀知识库已触发同步, namespace={}", namespace);
            }

            String content = contentBuilder.toString();
            log.info("语雀文档解析完成: sourceUrl={}, contentSize={}", sourceUrl, content.length());
            return content;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("语雀文档解析失败: {}", sourceUrl, e);
            throw new BusinessException(500, "语雀文档解析失败: " + e.getMessage());
        }
    }

    /**
     * 解析腾讯文档
     * TODO: 对接腾讯文档开放API (https://docs.qq.com/open)
     */
    private String parseTencentDoc(String sourceUrl, String configJson) {
        try {
            Map<String, Object> config = objectMapper.readValue(configJson,
                    new TypeReference<Map<String, Object>>() {});

            String accessToken = (String) config.getOrDefault("tencentDocToken", "");
            String clientId = (String) config.getOrDefault("tencentDocClientId", "");

            if (accessToken.isBlank() || clientId.isBlank()) {
                throw new BusinessException(400, "腾讯文档的ClientId或AccessToken未配置");
            }

            // TODO: 调用腾讯文档API获取文档内容
            // POST https://docs.qq.com/openapi/v2/document/get
            // Header: Access-Token: {accessToken}
            // Header: Client-Id: {clientId}
            // Body: {"fileId": "{fileId}"}

            StringBuilder contentBuilder = new StringBuilder();

            @SuppressWarnings("unchecked")
            List<String> fileIds = (List<String>) config.getOrDefault("tencentDocFileIds", List.of());
            for (String fileId : fileIds) {
                // TODO: 通过RestTemplate调用腾讯文档API获取每个文档的内容
                // String response = restTemplate.exchange(...)
                // contentBuilder.append(parseTencentDocResponse(response));
                log.info("腾讯文档待解析: fileId={}", fileId);
            }

            String content = contentBuilder.toString();
            log.info("腾讯文档解析完成: sourceUrl={}, contentSize={}", sourceUrl, content.length());
            return content;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("腾讯文档解析失败: {}", sourceUrl, e);
            throw new BusinessException(500, "腾讯文档解析失败: " + e.getMessage());
        }
    }

    @Override
    public void syncKnowledgeBase(KnowledgeBase kb) {
        LocalDateTime now = LocalDateTime.now();
        int totalChunks = 0;

        // 根据知识库类型同步
        if ("CODE".equalsIgnoreCase(kb.getType())) {
            // 代码类型: 解析 Git 仓库内容
            String content = parseContent("GIT", kb.getConfigJson(), kb.getConfigJson());
            if (content != null && !content.isBlank()) {
                // 创建一个虚拟文档来存储
                Document virtualDoc = new Document();
                virtualDoc.setKbId(kb.getId());
                virtualDoc.setTitle("[Git] " + kb.getName());
                virtualDoc.setSourceType("GIT");
                virtualDoc.setSourceUrl(kb.getConfigJson());
                virtualDoc.setFileType("code");
                virtualDoc.setStatus(1);
                virtualDoc.setChunkCount(0);
                documentMapper.insert(virtualDoc);

                int chunks = embeddingService.embedDocument(virtualDoc.getId(), kb.getId(), content);
                virtualDoc.setChunkCount(chunks);
                virtualDoc.setUpdatedAt(now);
                documentMapper.updateById(virtualDoc);
                totalChunks += chunks;
            }
        } else {
            // 文档类型: 遍历文档列表逐个解析和向量化
            List<Document> docs = documentMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Document>()
                            .eq(Document::getKbId, kb.getId())
                            .eq(Document::getStatus, 1)
            );

            for (Document doc : docs) {
                try {
                    String content = parseContent(doc.getSourceType(), doc.getSourceUrl(), kb.getConfigJson());
                    if (content != null && !content.isBlank()) {
                        int chunks = embeddingService.embedDocument(doc.getId(), kb.getId(), content);
                        doc.setChunkCount(chunks);
                        doc.setUpdatedAt(now);
                        documentMapper.updateById(doc);
                        totalChunks += chunks;
                    }
                } catch (Exception e) {
                    log.error("文档解析失败: docId={}, title={}", doc.getId(), doc.getTitle(), e);
                }
            }
        }

        // 更新知识库的chunkCount
        kb.setChunkCount(totalChunks);
        kb.setUpdatedAt(now);
        kbMapper.updateById(kb);

        log.info("知识库同步完成: kbId={}, name={}, totalChunks={}", kb.getId(), kb.getName(), totalChunks);
    }

    /**
     * 递归删除临时目录
     */
    private void deleteDirectory(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            try (var entries = Files.list(path)) {
                for (Path entry : entries.collect(Collectors.toList())) {
                    deleteDirectory(entry);
                }
            }
        }
        Files.deleteIfExists(path);
    }
}