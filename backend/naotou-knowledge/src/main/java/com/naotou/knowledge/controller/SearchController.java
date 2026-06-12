package com.naotou.knowledge.controller;

import com.naotou.common.dto.ChunkResult;
import com.naotou.common.dto.R;
import com.naotou.common.exception.BusinessException;
import com.naotou.knowledge.entity.KnowledgeBase;
import com.naotou.knowledge.mapper.KnowledgeBaseMapper;
import com.naotou.knowledge.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 内部语义搜索接口 (Feign调用)
 * 供 naotou-chat 等内部服务调用, 不走网关鉴权
 */
@Slf4j
@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class SearchController {

    private final EmbeddingService embeddingService;
    private final KnowledgeBaseMapper kbMapper;

    /**
     * 语义搜索
     */
    @GetMapping("/search")
    public R<List<ChunkResult>> search(
            @RequestParam String query,
            @RequestParam Long kbId,
            @RequestParam(defaultValue = "5") Integer topK,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        log.info("语义搜索请求: userId={}, kbId={}, topK={}, query={}", userId, kbId, topK, query);

        // 验证知识库属于当前用户
        KnowledgeBase kb = kbMapper.selectById(kbId);
        if (kb == null || !kb.getCreatedBy().equals(userId)) {
            throw new BusinessException(403, "无权访问该知识库");
        }

        List<ChunkResult> results = embeddingService.search(query, kbId, topK);
        log.info("语义搜索结果: kbId={}, count={}", kbId, results.size());
        return R.ok(results);
    }
}