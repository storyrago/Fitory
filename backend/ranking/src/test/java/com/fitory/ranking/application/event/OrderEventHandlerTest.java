package com.fitory.ranking.application.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.ranking.application.product.ProductNotFoundException;
import com.fitory.ranking.support.IntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OrderEventHandlerTest extends IntegrationTest {

    private static final Instant CONFIRMED_AT = Instant.parse("2026-12-14T01:00:00Z");

    @Autowired
    OrderEventHandler handler;

    private static OrderConfirmedEvent confirmed(UUID eventId, OrderConfirmedEvent.Line... lines) {
        return new OrderConfirmedEvent(eventId, 7, 3, CONFIRMED_AT, List.of(lines));
    }

    private static OrderCancellationCompletedEvent cancelled(UUID eventId, long orderLineId, int quantity) {
        return new OrderCancellationCompletedEvent(eventId, 7, 3, 1,
                List.of(new OrderCancellationCompletedEvent.Line(orderLineId, quantity)));
    }

    private Map<String, Object> purchase(long orderLineId) {
        return jdbc.sql("SELECT member_id, product_id, quantity, cancelled_quantity FROM member_purchases WHERE order_line_id = ?")
                .param(orderLineId).query().singleRow();
    }

    private long processed() {
        return jdbc.sql("SELECT count(*) FROM processed_events").query(Long.class).single();
    }

    @Test
    void 확정_이벤트의_줄마다_상품_번호를_찾아_구매를_넣는다() {
        products.variant(45, 75);
        products.variant(46, 80);

        assertThat(handler.handle(confirmed(UUID.randomUUID(),
                new OrderConfirmedEvent.Line(101, 45, 1), new OrderConfirmedEvent.Line(102, 46, 2)))).isTrue();

        assertThat(purchase(101)).containsEntry("member_id", 3L).containsEntry("product_id", 75L)
                .containsEntry("quantity", 1).containsEntry("cancelled_quantity", 0);
        assertThat(purchase(102)).containsEntry("product_id", 80L).containsEntry("quantity", 2);
        assertThat(products.variantCalls()).isEqualTo(1);
    }

    @Test
    void 같은_이벤트는_한_번만_처리한다() {
        products.variant(45, 75);
        UUID id = UUID.randomUUID();
        handler.handle(confirmed(id, new OrderConfirmedEvent.Line(101, 45, 1)));

        assertThat(handler.handle(confirmed(id, new OrderConfirmedEvent.Line(101, 45, 1)))).isFalse();
        assertThat(products.variantCalls()).isEqualTo(1);
    }

    @Test
    void 이미_있는_주문_줄은_넘어가고_product에_묻지_않는다() {
        products.variant(45, 75);
        handler.handle(confirmed(UUID.randomUUID(), new OrderConfirmedEvent.Line(101, 45, 1)));

        handler.handle(confirmed(UUID.randomUUID(), new OrderConfirmedEvent.Line(101, 45, 5)));

        assertThat(purchase(101)).containsEntry("quantity", 1);
        assertThat(products.variantCalls()).isEqualTo(1);
    }

    @Test
    void 취소는_취소_수량을_더하고_구매_수량을_넘지_않는다() {
        products.variant(45, 75);
        handler.handle(confirmed(UUID.randomUUID(), new OrderConfirmedEvent.Line(101, 45, 2)));

        handler.handle(cancelled(UUID.randomUUID(), 101, 1));
        assertThat(purchase(101)).containsEntry("cancelled_quantity", 1);

        handler.handle(cancelled(UUID.randomUUID(), 101, 5));
        assertThat(purchase(101)).containsEntry("cancelled_quantity", 2);
    }

    @Test
    void 확정보다_먼저_온_취소는_PurchaseNotFoundException이고_처리_기록도_남지_않는다() {
        assertThatThrownBy(() -> handler.handle(cancelled(UUID.randomUUID(), 101, 1)))
                .isInstanceOf(PurchaseNotFoundException.class);

        assertThat(processed()).isZero();
    }

    @Test
    void product가_모르는_variant면_ProductNotFoundException이다() {
        assertThatThrownBy(() -> handler.handle(confirmed(UUID.randomUUID(), new OrderConfirmedEvent.Line(101, 45, 1))))
                .isInstanceOf(ProductNotFoundException.class);

        assertThat(processed()).isZero();
    }
}
