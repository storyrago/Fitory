package com.fitory.product.domain;

/**
 * 상품 목록의 조건. 판매 중(ON_SALE)인 상품만 본다. null인 조건은 빼고 거른다.
 *
 * @param tsQuery SearchQuery.toTsQuery가 만든 식. null이면 검색하지 않는다
 */
public record ProductFilter(Category category, String subType, Long brandId, String tsQuery) {

    public boolean hasQuery() {
        return tsQuery != null;
    }
}
