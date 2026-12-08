package com.fitory.order.application;

import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderCancellation;
import com.fitory.order.domain.OrderEventType;
import com.fitory.order.domain.OutboxEvent;
import com.fitory.order.domain.OutboxEventRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * 주문 이벤트를 아웃박스에 쓴다. 상태를 바꾸는 트랜잭션 안에서만 부를 수 있다.
 * 상태 변경이 되돌려지면 이벤트도 함께 사라지고, 커밋되면 이벤트도 반드시 남는다.
 */
@Component
public class OrderEventOutbox {

    private final OutboxEventRepository events;
    private final JsonMapper json;
    private final Clock clock;

    public OrderEventOutbox(OutboxEventRepository events, JsonMapper json, Clock clock) {
        this.events = events;
        this.json = json;
        this.clock = clock;
    }

    /** order의 줄 번호가 정해진 뒤(저장 뒤)에 부른다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void orderConfirmed(Order order, Instant confirmedAt) {
        UUID eventId = UUID.randomUUID();
        OrderEventType type = OrderEventType.ORDER_CONFIRMED;
        OrderConfirmedEvent payload = new OrderConfirmedEvent(eventId, type.name(), order.getId(), order.getMemberId(),
                confirmedAt,
                order.getLines().stream()
                        .map(l -> new OrderConfirmedEvent.Line(l.getId(), l.getVariantId(), l.getQuantity()))
                        .toList());
        save(eventId, order.getId(), type, payload);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void cancellationCompleted(OrderCancellation cancellation) {
        UUID eventId = UUID.randomUUID();
        OrderEventType type = OrderEventType.ORDER_CANCELLATION_COMPLETED;
        OrderCancellationCompletedEvent payload = new OrderCancellationCompletedEvent(eventId, type.name(),
                cancellation.getOrderId(), cancellation.getMemberId(), cancellation.getId(),
                cancellation.getLines().stream()
                        .map(l -> new OrderCancellationCompletedEvent.Line(l.getOrderLineId(), l.getQuantity()))
                        .toList());
        save(eventId, cancellation.getOrderId(), type, payload);
    }

    private void save(UUID eventId, long orderId, OrderEventType type, Object payload) {
        events.save(OutboxEvent.create(eventId, orderId, type, json.writeValueAsString(payload), clock.instant()));
    }
}
