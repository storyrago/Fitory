package com.fitory.product.search;

/**
 * 검색 색인의 문서 하나. 찾기, 거르기, 정렬에 쓰는 값만 둔다. 가격과 품절 같은 카드의 값은 늘 PostgreSQL에서 읽는다.
 *
 * @param nameBrand 상품명 + 브랜드명
 * @param words     세부 유형·핏·소재·계절·두께의 검색어(search_words)
 * @param createdAt 1970년부터의 밀리초
 * @param sales30d  오늘(서울)을 포함한 최근 30일 판매량
 */
public record ProductDocument(long productId, String nameBrand, String words, String status, String category,
                              String subType, long brandId, long createdAt, int salePrice, int discountRate,
                              int wishCount, int sales30d, int ratingSum, int reviewCount) {
}
