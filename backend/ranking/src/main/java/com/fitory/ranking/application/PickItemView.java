package com.fitory.ranking.application;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fitory.ranking.application.product.ProductCard;

/** averageRating은 보정 전 평균이고 후기가 없으면 null이다. isNew면 "새로 나왔어요". */
public record PickItemView(ProductCard product, Double averageRating, int reviewCount,
                           @JsonProperty("isNew") boolean isNew) {
}
