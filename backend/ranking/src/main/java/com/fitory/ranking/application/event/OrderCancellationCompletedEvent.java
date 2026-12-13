package com.fitory.ranking.application.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.UUID;

/** 취소 완료. 줄마다 이번에 취소된 수량이다(누적이 아니다). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderCancellationCompletedEvent(UUID eventId, long orderId, long memberId, long cancellationId,
                                              List<Line> lines) implements OrderEvent {

    public OrderCancellationCompletedEvent {
        lines = lines == null ? List.of() : List.copyOf(lines);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Line(long orderLineId, int cancelledQuantity) {
    }
}
