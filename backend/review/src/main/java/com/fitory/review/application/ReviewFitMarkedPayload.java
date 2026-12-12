package com.fitory.review.application;

import com.fitory.review.domain.Fit;
import java.time.Instant;
import java.util.UUID;

/** review-events로 보내는 REVIEW_FIT_MARKED의 값(공통 계약 C). markedAt은 그 저장의 updated_at이다. */
public record ReviewFitMarkedPayload(UUID eventId, String type, long orderLineId, long memberId, Fit fit,
                                     Instant markedAt) {
}
