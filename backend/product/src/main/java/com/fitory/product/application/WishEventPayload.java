package com.fitory.product.application;

import java.time.Instant;
import java.util.UUID;

/** wishlist-events로 보내는 WISH_ADDED, WISH_REMOVED의 값(5-A 공통 계약 B). */
public record WishEventPayload(UUID eventId, String type, Instant occurredAt, long memberId, long productId) {
}
