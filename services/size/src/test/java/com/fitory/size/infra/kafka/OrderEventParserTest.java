package com.fitory.size.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.size.application.event.OrderCancellationCompletedEvent;
import com.fitory.size.application.event.OrderConfirmedEvent;
import com.fitory.size.application.event.OrderEvent;
import com.fitory.size.application.event.UnknownOrderEvent;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;

class OrderEventParserTest {

    private final OrderEventParser parser = new OrderEventParser();

    @Test
    void 확정_이벤트를_읽는다() {
        OrderEvent event = parser.parse("""
                {"eventId": "6f1c2b3a-0000-4000-8000-000000000001", "type": "ORDER_CONFIRMED", "orderId": 1,
                 "memberId": 3, "confirmedAt": "2026-12-08T10:00:00Z",
                 "lines": [{"orderLineId": 10, "variantId": 45, "quantity": 2}]}""");

        assertThat(event).isEqualTo(new OrderConfirmedEvent(UUID.fromString("6f1c2b3a-0000-4000-8000-000000000001"),
                1, 3, Instant.parse("2026-12-08T10:00:00Z"),
                java.util.List.of(new OrderConfirmedEvent.Line(10, 45, 2))));
    }

    @Test
    void 취소_완료_이벤트를_읽는다() {
        OrderEvent event = parser.parse("""
                {"eventId": "6f1c2b3a-0000-4000-8000-000000000002", "type": "ORDER_CANCELLATION_COMPLETED",
                 "orderId": 1, "memberId": 3, "cancellationId": 7,
                 "lines": [{"orderLineId": 10, "cancelledQuantity": 1}]}""");

        assertThat(event).isEqualTo(new OrderCancellationCompletedEvent(
                UUID.fromString("6f1c2b3a-0000-4000-8000-000000000002"), 1, 3, 7,
                java.util.List.of(new OrderCancellationCompletedEvent.Line(10, 1))));
    }

    @Test
    void 모르는_종류는_UnknownOrderEvent다() {
        assertThat(parser.parse("""
                {"eventId": "6f1c2b3a-0000-4000-8000-000000000003", "type": "ORDER_SHIPPED", "orderId": 1}"""))
                .isEqualTo(new UnknownOrderEvent("ORDER_SHIPPED"));
    }

    @Test
    void 깨진_JSON이면_JacksonException이다() {
        assertThatThrownBy(() -> parser.parse("{깨진")).isInstanceOf(JacksonException.class);
    }
}
