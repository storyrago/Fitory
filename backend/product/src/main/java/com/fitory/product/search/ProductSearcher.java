package com.fitory.product.search;

import com.fitory.product.domain.ProductFilter;
import com.fitory.product.domain.ProductSort;
import com.fitory.product.domain.RatingBaseline;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * 검색어에 맞는 상품의 번호와 순서를 OpenSearch에서 찾는다. 카드의 값은 PostgreSQL에서 읽는다.
 * 조건과 정렬은 JdbcProductQueryRepository와 같다. 한쪽을 고치면 다른 쪽도 고친다.
 */
@Component
public class ProductSearcher {

    /**
     * @param total 조건에 맞는 전체 상품 수
     * @param ids   이 페이지의 상품 번호. 정렬한 순서
     */
    public record SearchPage(long total, List<Long> ids) {
    }

    private final OpenSearchClient openSearch;

    public ProductSearcher(OpenSearchClient openSearch) {
        this.openSearch = openSearch;
    }

    /**
     * filter.text()가 있어야 한다. baseline은 RATING_DESC에서만 쓴다. offset + limit은 10,000을 넘을 수 없다.
     *
     * @throws SearchUnavailableException OpenSearch에 닿지 않거나 별칭이 없을 때
     */
    public SearchPage search(ProductFilter filter, ProductSort sort, RatingBaseline baseline, int limit,
                             long offset) {
        JsonNode hits = openSearch.search(Map.of(
                "query", Map.of("bool", Map.of("must", List.of(match(filter.text())), "filter", conditions(filter))),
                "sort", orderBy(sort, baseline),
                "from", offset,
                "size", limit,
                "track_total_hits", true,
                "_source", false)).path("hits");
        List<Long> ids = new ArrayList<>();
        hits.path("hits").forEach(hit -> ids.add(Long.parseLong(hit.path("_id").asString())));
        return new SearchPage(hits.path("total").path("value").asLong(), ids);
    }

    /** 모든 단어가 상품명·브랜드명이나 속성 중 어딘가에 있어야 한다. 검색어는 나누지 않고 nori에 맡긴다. */
    private static Map<String, Object> match(String text) {
        return Map.of("multi_match", Map.of(
                "query", text,
                "type", "cross_fields",
                "operator", "and",
                "fields", List.of("name_brand^1.0", "words^0.4")));
    }

    private static List<Map<String, Object>> conditions(ProductFilter filter) {
        List<Map<String, Object>> conditions = new ArrayList<>();
        conditions.add(term("status", "ON_SALE"));
        if (filter.category() != null) {
            conditions.add(term("category", filter.category().name()));
        }
        if (filter.subType() != null) {
            conditions.add(term("sub_type", filter.subType()));
        }
        if (filter.brandId() != null) {
            conditions.add(term("brand_id", filter.brandId()));
        }
        return conditions;
    }

    private static Map<String, Object> term(String field, Object value) {
        return Map.of("term", Map.of(field, value));
    }

    /** 정렬 값이 같은 상품의 순서가 페이지마다 흔들리지 않도록 상품 번호를 덧붙인다. */
    private static List<Map<String, Object>> orderBy(ProductSort sort, RatingBaseline baseline) {
        return switch (sort) {
            case RELEVANCE -> List.of(desc("_score"), desc("created_at"), desc("product_id"));
            case LATEST -> List.of(desc("created_at"), desc("product_id"));
            case PRICE_ASC -> List.of(asc("sale_price"), asc("product_id"));
            case PRICE_DESC -> List.of(desc("sale_price"), desc("product_id"));
            case DISCOUNT_DESC -> List.of(desc("discount_rate"), desc("product_id"));
            case SALES_DESC -> List.of(desc("sales_30d"), asc("product_id"));
            case RATING_DESC -> List.of(adjustedRating(baseline), desc("review_count"), asc("product_id"));
            case WISH_DESC -> List.of(desc("wish_count"), desc("created_at"), desc("product_id"));
        };
    }

    /**
     * 보정 평점 (rating_sum + C × m) ÷ (review_count + m). C가 소수 둘째 자리라 위아래에 100을 곱해 정수로 만든 뒤 나눈다.
     * 소수로 곱하면 평균이 C와 같은 상품과 후기 없는 상품이 끝자리에서 달라져, 같은 값으로 보는 PostgreSQL과 순서가 어긋난다.
     */
    private static Map<String, Object> adjustedRating(RatingBaseline baseline) {
        double priorSum = baseline.averageRating().movePointRight(2)
                .multiply(BigDecimal.valueOf(baseline.priorCount())).doubleValue();
        return Map.of("_script", Map.of("type", "number", "order", "desc", "script", Map.of(
                "lang", "painless",
                "source", "(100.0 * doc['rating_sum'].value + params.priorSum)"
                        + " / (100.0 * (doc['review_count'].value + params.m))",
                "params", Map.of("priorSum", priorSum, "m", (double) baseline.priorCount()))));
    }

    private static Map<String, Object> asc(String field) {
        return Map.of(field, "asc");
    }

    private static Map<String, Object> desc(String field) {
        return Map.of(field, "desc");
    }
}
