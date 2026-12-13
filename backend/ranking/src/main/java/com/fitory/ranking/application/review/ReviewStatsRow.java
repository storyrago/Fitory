package com.fitory.ranking.application.review;

/** review가 준 상품 하나의 숨기지 않은 후기 수와 별점 합. */
public record ReviewStatsRow(long productId, int count, long ratingSum) {
}
