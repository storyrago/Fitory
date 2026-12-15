package com.fitory.review.application;

import java.time.Instant;
import java.util.UUID;

/** review-events로 보내는 REVIEW_STATS_CHANGED의 값(5-A 공통 계약 B). 늘고 준 양이 아니라 지금 합계다. */
public record ReviewStatsChangedPayload(UUID eventId, String type, Instant occurredAt, long productId,
                                        int reviewCount, long ratingSum, long version) {
}
