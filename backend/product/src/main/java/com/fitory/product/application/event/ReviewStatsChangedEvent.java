package com.fitory.product.application.event;

import java.util.UUID;

/** 상품 하나의 지금 후기 수, 별점 합, 버전(5-A 공통 계약 B). */
public record ReviewStatsChangedEvent(UUID eventId, long productId, int reviewCount, long ratingSum, long version)
        implements ReviewEvent {
}
