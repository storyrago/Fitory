package com.fitory.review.domain;

public enum ReviewEventType {
    REVIEW_FIT_MARKED,
    /** 상품별 후기 합계가 바뀌었다. aggregate_id는 상품 번호다. */
    REVIEW_STATS_CHANGED
}
