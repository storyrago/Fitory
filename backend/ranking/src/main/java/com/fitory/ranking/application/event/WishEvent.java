package com.fitory.ranking.application.event;

import java.time.Instant;
import java.util.UUID;

/** wishlist-events의 WISH_ADDED, WISH_REMOVED(5-A 공통 계약 B). */
public record WishEvent(UUID eventId, String type, Instant occurredAt, long memberId, long productId) {
}
