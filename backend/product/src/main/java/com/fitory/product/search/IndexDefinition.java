package com.fitory.product.search;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 인덱스의 설정과 매핑, 그리고 그 매핑에 맞춘 문서의 모양. */
public final class IndexDefinition {

    /** 설정, 매핑, 문서의 값을 만드는 규칙 중 하나라도 바꾸면 올린다. 다르면 전체 재색인을 한다. */
    public static final int SCHEMA_VERSION = 1;

    private static final String TOKENIZER = "nori_dict_tokenizer";
    private static final String ANALYZER = "nori_dict";

    private IndexDefinition() {}

    /** @param words 사용자 사전에 넣을 단어 */
    public static Map<String, Object> body(List<String> words) {
        return Map.of("settings", Map.of("index", settings(words)), "mappings", mappings());
    }

    private static Map<String, Object> settings(List<String> words) {
        return Map.of(
                "number_of_shards", 1,
                "number_of_replicas", 0,
                "refresh_interval", "1s",
                "analysis", Map.of(
                        "tokenizer", Map.of(TOKENIZER, Map.of(
                                "type", "nori_tokenizer",
                                "decompound_mode", "discard",
                                "user_dictionary_rules", words)),
                        "analyzer", Map.of(ANALYZER, Map.of(
                                "type", "custom",
                                "tokenizer", TOKENIZER,
                                "filter", List.of("nori_part_of_speech", "nori_readingform", "lowercase")))));
    }

    private static Map<String, Object> mappings() {
        // 글 길이를 점수에 넣지 않는다. 속성 단어가 적게 적힌 상품이 위로 오지 않게 한다
        Map<String, Object> text = Map.of("type", "text", "analyzer", ANALYZER, "norms", false);
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("product_id", type("long"));
        properties.put("name_brand", text);
        properties.put("words", text);
        properties.put("status", type("keyword"));
        properties.put("category", type("keyword"));
        properties.put("sub_type", type("keyword"));
        properties.put("brand_id", type("long"));
        properties.put("created_at", Map.of("type", "date", "format", "epoch_millis"));
        properties.put("sale_price", type("integer"));
        properties.put("discount_rate", type("integer"));
        properties.put("wish_count", type("integer"));
        properties.put("sales_30d", type("integer"));
        properties.put("rating_sum", type("integer"));
        properties.put("review_count", type("integer"));
        return Map.of("dynamic", "strict", "_meta", Map.of("schema_version", SCHEMA_VERSION),
                "properties", properties);
    }

    private static Map<String, Object> type(String type) {
        return Map.of("type", type);
    }

    /** 매핑의 필드 이름으로 바꾼 문서. */
    static Map<String, Object> source(ProductDocument document) {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("product_id", document.productId());
        source.put("name_brand", document.nameBrand());
        source.put("words", document.words());
        source.put("status", document.status());
        source.put("category", document.category());
        source.put("sub_type", document.subType());
        source.put("brand_id", document.brandId());
        source.put("created_at", document.createdAt());
        source.put("sale_price", document.salePrice());
        source.put("discount_rate", document.discountRate());
        source.put("wish_count", document.wishCount());
        source.put("sales_30d", document.sales30d());
        source.put("rating_sum", document.ratingSum());
        source.put("review_count", document.reviewCount());
        return source;
    }
}
