package com.fitory.ranking.application.product;

/** 상품 목록 항목과 같은 모양. 응답할 때마다 product에서 받으므로 가격과 품절이 늘 최신이다. */
public record ProductCard(long id, String brandName, String name, String mainImage, int listPrice, int discountRate,
                          int salePrice, boolean soldOut) {
}
