package com.fitory.size.application.event;

import com.fitory.size.domain.FitFeedback;
import java.time.Instant;
import java.util.UUID;

/** 후기에서 핏을 골랐다. markedAt은 그 후기 저장 시각이고, 마이페이지 표시 시각과 비교해 늦은 쪽이 남는다. */
public record ReviewFitMarkedEvent(UUID eventId, long orderLineId, long memberId, FitFeedback fit, Instant markedAt)
        implements ReviewEvent {
}
