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

            // 4. 分批调用 EmbeddingModel 生成向量（API 限制每批最多 10 条）
            int batchSize = 10;
            for (int i = 0; i < chunkTexts.size(); i += batchSize) {
                int end = Math.min(i + batchSize, chunkTexts.size());
                List<String> batch = chunkTexts.subList(i, end);
                List<float[]> batchEmbeddings = embeddingModel.embed(batch);

                for (int j = 0; j < batch.size(); j++) {
                    if (j < batchEmbeddings.size()) {
                        chunks.get(i + j).setEmbedding(batchEmbeddings.get(j));
                    }
                }
                log.debug("向量批次完成: docId={}, batch={}-{}/{}",
                        documentId, i, end, chunkTexts.size());
            }
            log.info("向量生成完成: docId={}, total={}", documentId, chunkTexts.size());

            // 5. 批量写入 VectorStore
            vectorStore.add(chunks);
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