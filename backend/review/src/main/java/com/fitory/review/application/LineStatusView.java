package com.fitory.review.application;

import com.fitory.review.domain.ReviewLineStatus;

/** 주문 상세의 줄 하나. reviewId는 후기가 있을 때만(숨긴 후기 포함). */
public record LineStatusView(long orderLineId, ReviewLineStatus status, Long reviewId) {
}
