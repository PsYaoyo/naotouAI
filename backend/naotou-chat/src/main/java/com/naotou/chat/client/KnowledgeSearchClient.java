package com.naotou.chat.client;

import com.naotou.common.dto.ChunkResult;
import com.naotou.common.dto.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.loadbalancer.reactive.ReactorLoadBalancerExchangeFilterFunction;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 知识库搜索客户端（WebFlux WebClient，通过 Nacos 负载均衡）
 */
@Slf4j
@Component
public class KnowledgeSearchClient {

    private final WebClient webClient;

    public KnowledgeSearchClient(ReactorLoadBalancerExchangeFilterFunction lbFunction) {
        this.webClient = WebClient.builder()
                .baseUrl("http://naotou-knowledge")
                .filter(lbFunction)
                .build();
    }

    public Mono<R<List<ChunkResult>>> search(String query, Long kbId, int topK, Long userId) {
        return webClient.get()
                .uri(uri -> uri.path("/api/knowledge/search")
                        .queryParam("query", query)
                        .queryParam("kbId", kbId)
                        .queryParam("topK", topK)
                        .build())
                .header("X-User-Id", userId != null ? userId.toString() : "")
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<R<List<ChunkResult>>>() {})
                .onErrorResume(e -> {
                    log.warn("知识库搜索失败 kbId={}: {}", kbId, e.getMessage());
                    return Mono.just(R.fail("搜索失败"));
                });
    }
}