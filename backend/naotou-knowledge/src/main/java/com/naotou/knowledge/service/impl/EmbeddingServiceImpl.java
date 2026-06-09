package com.naotou.knowledge.service.impl;

import com.naotou.common.constant.KnowledgeConstants;
import com.naotou.common.dto.ChunkResult;
import com.naotou.knowledge.service.EmbeddingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class EmbeddingServiceImpl implements EmbeddingService {

    private final EmbeddingModel embeddingModel;
    private final VectorStore vectorStore;
    private final JdbcTemplate pgJdbcTemplate;

    @Value("${naotou.knowledge.chunk-size:500}")
    private int chunkSize;

    @Value("${naotou.knowledge.chunk-overlap:50}")
    private int chunkOverlap;

    @Value("${spring.ai.vectorstore.pgvector.dimensions:1024}")
    private int vectorDimensions;

    public EmbeddingServiceImpl(EmbeddingModel embeddingModel,
                                VectorStore vectorStore,
                                JdbcTemplate pgJdbcTemplate) {
        this.embeddingModel = embeddingModel;
        this.vectorStore = vectorStore;
        this.pgJdbcTemplate = pgJdbcTemplate;
    }

    /**
     * 启动时确保 vector_store 表存在，维度与编码模型一致
     */
    @PostConstruct
    public void initVectorStoreTable() {
        try {
            pgJdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector");
        } catch (Exception e) {
            log.warn("pgvector 扩展创建失败（可能已存在）: {}", e.getMessage());
        }
        String ddl = String.format(
                "CREATE TABLE IF NOT EXISTS vector_store (" +
                "  id UUID DEFAULT gen_random_uuid() PRIMARY KEY, " +
                "  content TEXT, " +
                "  metadata JSONB, " +
                "  embedding vector(%d)" +
                ")", vectorDimensions);
        pgJdbcTemplate.execute(ddl);
        log.info("vector_store 表已就绪, dimensions={}", vectorDimensions);
    }

    @Override
    public int embedDocument(Long documentId, Long kbId, String sourceUrl) {
        Path filePath = Path.of(sourceUrl);
        if (!Files.isRegularFile(filePath)) {
            log.error("文件不存在: {}", sourceUrl);
            return 0;
        }

        try {
            // 1. 使用 TikaDocumentReader 读取文件
            TikaDocumentReader reader = new TikaDocumentReader(new FileSystemResource(sourceUrl));
            List<Document> documents = reader.read();
            log.info("TikaDocumentReader 读取完成: docId={}, path={}, docs={}",
                    documentId, sourceUrl, documents.size());

            if (documents.isEmpty()) {
                log.warn("文件内容为空: {}", sourceUrl);
                return 0;
            }

            // 2. 使用 TokenTextSplitter 分割
            TokenTextSplitter splitter = new TokenTextSplitter(
                    chunkSize, chunkOverlap, 5, 10000, true);
            List<Document> chunks = splitter.apply(documents);

            if (chunks.isEmpty()) {
                log.warn("文件分割后无内容: {}", sourceUrl);
                return 0;
            }

            log.info("TokenTextSplitter 分割完成: docId={}, chunks={}", documentId, chunks.size());

            // 3. 为每个 chunk 添加元数据
            List<String> chunkTexts = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                Document chunk = chunks.get(i);
                chunk.getMetadata().put("document_id", documentId);
                chunk.getMetadata().put("kb_id", kbId);
                chunk.getMetadata().put("chunk_index", i);
                chunkTexts.add(chunk.getContent());
            }

            embedAndStore(chunks, chunkTexts);
            log.info("文档向量化并存储完成: docId={}, chunks={}", documentId, chunks.size());
            return chunks.size();

        } catch (Exception e) {
            log.error("文档向量化失败: docId={}, path={}", documentId, sourceUrl, e);
            throw new RuntimeException("文档向量化失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteDocumentChunks(Long documentId) {
        pgJdbcTemplate.update(
                "DELETE FROM vector_store WHERE metadata->>'document_id' = ?",
                documentId.toString()
        );
        log.info("文档向量已删除: documentId={}", documentId);
    }

    @Override
    public void deleteKbChunks(Long kbId) {
        pgJdbcTemplate.update(
                "DELETE FROM vector_store WHERE metadata->>'kb_id' = ?",
                kbId.toString()
        );
        log.info("知识库向量已删除: kbId={}", kbId);
    }

    @Override
    public int embedCodeFile(Long kbId, String filePath, String sourceUrl) {
        Path path = Path.of(sourceUrl);
        if (!Files.isRegularFile(path)) {
            log.error("文件不存在: {}", sourceUrl);
            return 0;
        }
        try {
            // 读取 → 分块 → 嵌入 → 存储（元数据用 kbId + filePath）
            TikaDocumentReader reader = new TikaDocumentReader(new FileSystemResource(sourceUrl));
            List<Document> docs = reader.read();
            if (docs.isEmpty()) return 0;

            TokenTextSplitter splitter = new TokenTextSplitter(chunkSize, chunkOverlap, 5, 10000, true);
            List<Document> chunks = splitter.apply(docs);
            if (chunks.isEmpty()) return 0;

            List<String> texts = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                Document c = chunks.get(i);
                c.getMetadata().put("kb_id", kbId);
                c.getMetadata().put("file_path", filePath);
                c.getMetadata().put("chunk_index", i);
                texts.add(c.getContent());
            }

            embedAndStore(chunks, texts);
            log.info("代码文件向量化完成: kbId={}, path={}, chunks={}", kbId, filePath, chunks.size());
            return chunks.size();
        } catch (Exception e) {
            log.error("代码文件向量化失败: kbId={}, path={}", kbId, sourceUrl, e);
            return 0;
        }
    }

    private void embedAndStore(List<Document> chunks, List<String> texts) {
        int batchSize = 10;
        for (int i = 0; i < texts.size(); i += batchSize) {
            int end = Math.min(i + batchSize, texts.size());
            List<String> batch = texts.subList(i, end);
            List<float[]> embs = embeddingModel.embed(batch);
            for (int j = 0; j < batch.size(); j++) {
                if (j < embs.size()) chunks.get(i + j).setEmbedding(embs.get(j));
            }
        }
        vectorStore.add(chunks);
    }

    @Override
    public List<ChunkResult> search(String query, Long kbId, int topK) {
        if (query == null || query.isBlank()) {
            return Collections.emptyList();
        }

        SearchRequest request = SearchRequest.query(query)
                .withTopK(topK)
                .withFilterExpression(new Filter.Expression(
                        Filter.ExpressionType.EQ,
                        new Filter.Key("kb_id"),
                        new Filter.Value(kbId)));

        List<Document> results = vectorStore.similaritySearch(request);

        return results.stream().map(doc -> {
            Map<String, Object> meta = doc.getMetadata();
            return ChunkResult.builder()
                    .chunkId(null)
                    .documentId(meta.get("document_id") != null
                            ? Long.parseLong(meta.get("document_id").toString()) : null)
                    .kbId(kbId)
                    .content(doc.getContent())
                    .score(meta.get("distance") != null
                            ? Double.parseDouble(meta.get("distance").toString()) : null)
                    .documentTitle("")
                    .build();
        }).collect(Collectors.toList());
    }
}