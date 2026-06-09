package com.naotou.knowledge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.naotou.knowledge.entity.KnowledgeBase;
import com.naotou.knowledge.mapper.KnowledgeBaseMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时同步调度器
 * 每隔60秒检查一次，对到了同步周期的知识库触发同步
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SyncSchedulerService {

    private final KnowledgeBaseMapper kbMapper;
    private final KnowledgeBaseService knowledgeBaseService;

    /**
     * 定时检查并触发同步
     * 固定频率每60秒执行一次
     */
//    @Scheduled(fixedRate = 60000)
    public void checkAndSync() {
        log.debug("开始检查定时同步任务...");

        LocalDateTime now = LocalDateTime.now();

        // 查询所有启用了定时同步且状态正常的知识库
        List<KnowledgeBase> kbList = kbMapper.selectList(
                new LambdaQueryWrapper<KnowledgeBase>()
                        .eq(KnowledgeBase::getStatus, 1)
                        .gt(KnowledgeBase::getSyncInterval, 0)
        );

        for (KnowledgeBase kb : kbList) {
            try {
                if (shouldSync(kb, now)) {
                    log.info("触发定时同步: kbId={}, name={}, interval={}min",
                            kb.getId(), kb.getName(), kb.getSyncInterval());
                    knowledgeBaseService.triggerSync(kb.getId(), kb.getCreatedBy());
                }
            } catch (Exception e) {
                log.error("检查同步失败: kbId={}", kb.getId(), e);
            }
        }

        if (!kbList.isEmpty()) {
            log.debug("定时同步检查完成: total={}", kbList.size());
        }
    }

    /**
     * 判断知识库是否需要同步
     * 条件: 上次同步时间 + syncInterval分钟 < 当前时间
     */
    private boolean shouldSync(KnowledgeBase kb, LocalDateTime now) {
        if (kb.getLastSyncAt() == null) {
            // 从未同步过，需要同步
            return true;
        }
        LocalDateTime nextSyncTime = kb.getLastSyncAt().plusMinutes(kb.getSyncInterval());
        return now.isAfter(nextSyncTime);
    }
}