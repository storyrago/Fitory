package com.fitory.order.application;

import java.util.List;
import java.util.UUID;

/** order-events의 ORDER_CANCELLATION_COMPLETED 본문. cancelledQuantity는 이번 취소로 줄어든 수량이다. */
public record OrderCancellationCompletedEvent(UUID eventId, String type, long orderId, long memberId,
                                              long cancellationId, List<Line> lines) {

    public record Line(long orderLineId, int cancelledQuantity) {}
}
