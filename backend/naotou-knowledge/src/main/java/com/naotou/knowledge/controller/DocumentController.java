package com.naotou.knowledge.controller;

import com.naotou.common.dto.R;
import com.naotou.common.exception.BusinessException;
import com.naotou.knowledge.entity.Document;
import com.naotou.knowledge.service.FileStorageService;
import com.naotou.knowledge.service.KnowledgeBaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

/**
 * 文档管理接口
 */
@Slf4j
@RestController
@RequestMapping("/api/knowledge-bases/{kbId}/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final KnowledgeBaseService knowledgeBaseService;
    private final FileStorageService fileStorageService;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "txt", "md", "csv", "xlsx", "pptx"
    );

    @GetMapping
    public R<List<Document>> list(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long kbId) {
        log.info("查询文档列表: userId={}, kbId={}", userId, kbId);
        return R.ok(knowledgeBaseService.getDocuments(kbId, userId));
    }

    /**
     * 上传文件 — 存储到本地磁盘，数据库记录绑定文件路径
     */
    @PostMapping(consumes = "multipart/form-data")
    @Transactional
    public R<Document> uploadFile(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long kbId,
            @RequestParam("file") MultipartFile file) {

        log.info("文件上传: userId={}, kbId={}, fileName={}, size={}",
                userId, kbId, file.getOriginalFilename(), file.getSize());

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(400, "文件大小超过限制（最大 5MB）");
        }
        if (file.getSize() == 0) {
            throw new BusinessException(400, "文件为空");
        }
        String ext = getExtension(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException(400, "不支持的文件格式: ." + ext);
        }

        // 1. 先存储文件到本地磁盘
        String storedPath = fileStorageService.store(file);

        // 2. 创建数据库记录（sourceUrl = 文件存储路径）
        Document doc = new Document();
        doc.setTitle(file.getOriginalFilename());
        doc.setSourceType("FILE");
        doc.setSourceUrl(storedPath);
        doc.setFileType(ext);
        doc.setFileSize(file.getSize());
        doc.setStatus(1);
        Document created = knowledgeBaseService.addDocument(kbId, doc, userId);

        log.info("文件已存储: docId={}, path={}", created.getId(), storedPath);
        return R.ok(created);
    }

    @PostMapping(consumes = "application/json")
    public R<Document> addDocument(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long kbId,
            @RequestBody Document doc) {
        log.info("添加文档: userId={}, kbId={}, title={}, sourceType={}",
                userId, kbId, doc.getTitle(), doc.getSourceType());
        return R.ok(knowledgeBaseService.addDocument(kbId, doc, userId));
    }

    @DeleteMapping("/{docId}")
    public R<Void> delete(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long kbId,
            @PathVariable Long docId) {
        log.info("删除文档: userId={}, kbId={}, docId={}", userId, kbId, docId);
        knowledgeBaseService.deleteDocument(kbId, docId, userId);
        return R.ok();
    }

    @PostMapping("/batch-delete")
    public R<Void> batchDelete(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long kbId,
            @RequestBody List<Long> docIds) {
        log.info("批量删除文档: userId={}, kbId={}, count={}", userId, kbId, docIds.size());
        knowledgeBaseService.batchDeleteDocuments(kbId, docIds, userId);
        return R.ok();
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "unknown";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}