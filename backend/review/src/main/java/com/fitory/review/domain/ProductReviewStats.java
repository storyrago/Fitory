package com.fitory.review.domain;

/** 상품 하나의 숨기지 않은 후기 수, 별점 합, 버전. 버전은 바뀔 때마다 1씩 오른다. */
public record ProductReviewStats(long productId, int reviewCount, long ratingSum, long version) {
}
