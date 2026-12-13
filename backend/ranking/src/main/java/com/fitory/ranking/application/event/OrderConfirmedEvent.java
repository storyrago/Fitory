package com.fitory.ranking.application.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** 주문 확정. 실측은 들어 있지 않다. 받는 쪽이 product에서 가져온다. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderConfirmedEvent(UUID eventId, long orderId, long memberId, Instant confirmedAt, List<Line> lines)
        implements OrderEvent {

    public OrderConfirmedEvent {
        lines = lines == null ? List.of() : List.copyOf(lines);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Line(long orderLineId, long variantId, int quantity) {
    }
}
