package com.fitory.order.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** order-events의 ORDER_CONFIRMED 본문. 필드 이름과 순서가 계약 B다. 실측은 넣지 않는다. */
public record OrderConfirmedEvent(UUID eventId, String type, long orderId, long memberId, Instant confirmedAt,
                                  List<Line> lines) {

    public record Line(long orderLineId, long variantId, int quantity) {}
}
