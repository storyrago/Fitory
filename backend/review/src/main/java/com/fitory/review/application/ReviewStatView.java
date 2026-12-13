package com.fitory.review.application;

/** 상품 하나의 숨기지 않은 후기 수와 별점 합. ranking이 보정 평점을 계산한다. */
public record ReviewStatView(long productId, int count, long ratingSum) {
}
