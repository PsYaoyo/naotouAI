package com.naotou.chat.client;

import com.naotou.common.dto.ChunkResult;
import com.naotou.common.dto.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 知识库搜索 Feign 客户端
 */
@FeignClient(name = "naotou-knowledge", path = "/api/knowledge")
public interface KnowledgeFeignClient {

    @GetMapping("/search")
    R<List<ChunkResult>> search(
            @RequestParam("query") String query,
            @RequestParam("kbId") Long kbId,
            @RequestParam(value = "topK", defaultValue = "5") Integer topK,
            @RequestHeader("X-User-Id") Long userId
    );
}