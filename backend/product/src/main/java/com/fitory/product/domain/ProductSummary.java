package com.fitory.product.domain;

public record ProductSummary(long id, String brandName, String name, String mainImage,
                             int listPrice, int discountRate, int salePrice, boolean soldOut) {
}
