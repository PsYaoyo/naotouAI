package com.naotou.knowledge.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.naotou.common.dto.R;
import com.naotou.knowledge.entity.KnowledgeBase;
import com.naotou.knowledge.service.KnowledgeBaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 知识库管理接口
 */
@Slf4j
@RestController
@RequestMapping("/api/knowledge-bases")
@RequiredArgsConstructor
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    /**
     * 获取知识库列表
     */
    @GetMapping
    public R<Page<KnowledgeBase>> list(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {

        log.info("查询知识库列表: userId={}, type={}, keyword={}, page={}, size={}",
                userId, type, keyword, page, size);
        Page<KnowledgeBase> result = knowledgeBaseService.listKbs(userId, type, keyword, page, size);
        return R.ok(result);
    }

    /**
     * 创建知识库
     */
    @PostMapping
    public R<KnowledgeBase> create(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestBody KnowledgeBase kb) {

        log.info("创建知识库: userId={}, name={}, type={}", userId, kb.getName(), kb.getType());
        KnowledgeBase created = knowledgeBaseService.createKb(kb, userId);
        return R.ok(created);
    }

    /**
     * 获取知识库详情
     */
    @GetMapping("/{id}")
    public R<KnowledgeBase> detail(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long id) {

        log.info("获取知识库详情: userId={}, id={}", userId, id);
        KnowledgeBase kb = knowledgeBaseService.getKb(id, userId);
        return R.ok(kb);
    }

    /**
     * 更新知识库
     */
    @PutMapping("/{id}")
    public R<KnowledgeBase> update(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long id,
            @RequestBody KnowledgeBase kb) {

        log.info("更新知识库: userId={}, id={}, name={}", userId, id, kb.getName());
        KnowledgeBase updated = knowledgeBaseService.updateKb(id, kb, userId);
        return R.ok(updated);
    }

    /**
     * 删除知识库
     */
    @DeleteMapping("/{id}")
    public R<Void> delete(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long id) {

        log.info("删除知识库: userId={}, id={}", userId, id);
        knowledgeBaseService.deleteKb(id, userId);
        return R.ok();
    }

    /**
     * 触发知识库同步
     */
    @PostMapping("/{id}/sync")
    public R<String> sync(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @PathVariable Long id) {

        log.info("触发知识库同步: userId={}, id={}", userId, id);
        knowledgeBaseService.triggerSync(id, userId);
        return R.ok("同步任务已触发");
    }
}