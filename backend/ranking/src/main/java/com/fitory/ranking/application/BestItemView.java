package com.fitory.ranking.application;

import com.fitory.ranking.application.product.ProductCard;

/** averageRating은 보정 전 평균이고 후기가 없으면 null이다. */
public record BestItemView(int rank, ProductCard product, Double averageRating, int reviewCount) {
}
