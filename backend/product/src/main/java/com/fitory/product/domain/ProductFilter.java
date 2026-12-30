package com.fitory.product.domain;

/**
 * 상품 목록의 조건. 판매 중(ON_SALE)인 상품만 본다. null인 조건은 빼고 거른다.
 *
 * @param tsQuery SearchQuery.toTsQuery가 만든 식(PostgreSQL 검색용). null이면 검색하지 않는다
 * @param text    사용자가 쓴 검색어에서 앞뒤 공백을 뺀 값(OpenSearch 검색용). 검색하지 않으면 null
 */
public record ProductFilter(Category category, String subType, Long brandId, String tsQuery, String text) {

    public boolean hasQuery() {
        return tsQuery != null;
    }
}
