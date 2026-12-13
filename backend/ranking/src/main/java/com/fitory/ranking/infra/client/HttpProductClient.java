package com.fitory.ranking.infra.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fitory.ranking.application.product.ProductCard;
import com.fitory.ranking.application.product.ProductNotFoundException;
import com.fitory.ranking.application.product.ProductStatsRow;
import com.fitory.ranking.application.product.ProductUnavailableException;
import com.fitory.ranking.domain.SubTypes;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpProductClient implements ProductClient {

    private static final Logger log = LoggerFactory.getLogger(HttpProductClient.class);

    /** product의 /internal/products/cards가 한 번에 받는 최대 개수. */
    static final int CARD_BATCH = 100;

    /** product의 /internal/variants가 한 번에 받는 최대 개수. */
    static final int VARIANT_BATCH = 50;

    private final RestClient productClient;

    public HttpProductClient(@Qualifier("productClient") RestClient productClient) {
        this.productClient = productClient;
    }

    @Override
    public List<ProductStatsRow> stats() {
        List<StatsBody> body;
        try {
            body = productClient.get().uri("/internal/products/stats").retrieve()
                    .body(new ParameterizedTypeReference<List<StatsBody>>() {});
        } catch (RestClientException e) {
            log.warn("product에서 상품 통계를 받지 못했습니다: {}", e.getMessage());
            throw new ProductUnavailableException("product에서 상품 통계를 받지 못했습니다", e);
        }
        if (body == null) {
            throw new ProductUnavailableException("product 통계 응답이 비어 있습니다", null);
        }
        List<ProductStatsRow> rows = new ArrayList<>();
        for (StatsBody b : body) {
            if (b == null || b.productId() == null || b.category() == null || b.subType() == null
                    || b.launchedAt() == null || b.sales30d() == null) {
                throw new ProductUnavailableException("product 통계 응답에 필요한 값이 없습니다", null);
            }
            Optional<SubTypes.SubType> subType = SubTypes.of(b.subType())
                    .filter(s -> s.category().name().equals(b.category()));
            if (subType.isEmpty()) {
                log.warn("모르는 세부 유형이라 통계에서 뺍니다. 상품 {}: {}/{}", b.productId(), b.category(), b.subType());
                continue;
            }
            rows.add(new ProductStatsRow(b.productId(), subType.get().category(), b.subType(), b.launchedAt(),
                    b.sales30d()));
        }
        return rows;
    }

    @Override
    public List<ProductCard> cards(Collection<Long> productIds) {
        List<Long> ids = productIds.stream().distinct().toList();
        List<ProductCard> cards = new ArrayList<>();
        for (int from = 0; from < ids.size(); from += CARD_BATCH) {
            String joined = ids.subList(from, Math.min(from + CARD_BATCH, ids.size())).stream()
                    .map(String::valueOf).collect(Collectors.joining(","));
            List<ProductCard> part;
            try {
                part = productClient.get().uri("/internal/products/cards?ids={ids}", joined).retrieve()
                        .body(new ParameterizedTypeReference<List<ProductCard>>() {});
            } catch (RestClientException e) {
                log.warn("product에서 상품 카드를 받지 못했습니다: {}", e.getMessage());
                throw new ProductUnavailableException("product에서 상품 카드를 받지 못했습니다", e);
            }
            if (part == null) {
                throw new ProductUnavailableException("product 카드 응답이 비어 있습니다", null);
            }
            cards.addAll(part);
        }
        return cards;
    }

    @Override
    public Map<Long, Long> productIdsOf(Collection<Long> variantIds) {
        List<Long> ids = variantIds.stream().distinct().toList();
        Map<Long, Long> found = new HashMap<>();
        for (int from = 0; from < ids.size(); from += VARIANT_BATCH) {
            String joined = ids.subList(from, Math.min(from + VARIANT_BATCH, ids.size())).stream()
                    .map(String::valueOf).collect(Collectors.joining(","));
            List<VariantBody> part;
            try {
                part = productClient.get().uri("/internal/variants?ids={ids}", joined).retrieve()
                        .body(new ParameterizedTypeReference<List<VariantBody>>() {});
            } catch (RestClientException e) {
                log.warn("product에 variant를 묻지 못했습니다: {}", e.getMessage());
                throw new ProductUnavailableException("product에 variant를 묻지 못했습니다", e);
            }
            if (part == null) {
                throw new ProductUnavailableException("product variant 응답이 비어 있습니다", null);
            }
            for (VariantBody b : part) {
                if (b == null || b.variantId() == null || b.productId() == null) {
                    throw new ProductUnavailableException("product variant 응답에 필요한 값이 없습니다", null);
                }
                found.put(b.variantId(), b.productId());
            }
        }
        for (Long id : ids) {
            if (!found.containsKey(id)) {
                throw new ProductNotFoundException(id);
            }
        }
        return found;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record VariantBody(Long variantId, Long productId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record StatsBody(Long productId, String category, String subType, LocalDate launchedAt, Integer sales30d) {
    }
}
