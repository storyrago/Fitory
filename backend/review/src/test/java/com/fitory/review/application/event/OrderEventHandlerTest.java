package com.fitory.review.application.event;

import static com.fitory.review.support.ReviewTestData.insertReview;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.review.application.product.ProductUnavailableException;
import com.fitory.review.domain.ReviewEligibility;
import com.fitory.review.domain.ReviewEligibilityRepository;
import com.fitory.review.support.FakeProductClient;
import com.fitory.review.support.IntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OrderEventHandlerTest extends IntegrationTest {

    private static final Instant CONFIRMED_AT = Instant.parse("2026-12-11T10:00:00Z");

    @Autowired
    OrderEventHandler handler;

    @Autowired
    ReviewEligibilityRepository eligibilities;

    private static OrderConfirmedEvent confirmed(UUID eventId, long orderId, OrderConfirmedEvent.Line... lines) {
        return new OrderConfirmedEvent(eventId, orderId, 3, CONFIRMED_AT, List.of(lines));
    }

    private static OrderCancellationCompletedEvent cancelled(long orderId, long orderLineId, int quantity) {
        return new OrderCancellationCompletedEvent(UUID.randomUUID(), orderId, 3, 1,
                List.of(new OrderCancellationCompletedEvent.Line(orderLineId, quantity)));
    }

    private long processedCount() {
        return jdbc.sql("SELECT count(*) FROM processed_events").query(Long.class).single();
    }

    private boolean hidden(long reviewId) {
        return jdbc.sql("SELECT hidden FROM reviews WHERE id = ?").param(reviewId).query(Boolean.class).single();
    }

    @Test
    void 확정_이벤트로_줄마다_자격을_만든다() {
        products.put(45, FakeProductClient.tee());
        long first = nextId();
        long second = nextId();

        boolean handled = handler.handle(confirmed(UUID.randomUUID(), 7,
                new OrderConfirmedEvent.Line(first, 45, 2), new OrderConfirmedEvent.Line(second, 45, 1)));

        assertThat(handled).isTrue();
        ReviewEligibility line = eligibilities.findById(first).orElseThrow();
        assertThat(line.getMemberId()).isEqualTo(3);
        assertThat(line.getOrderId()).isEqualTo(7);
        assertThat(line.getProductId()).isEqualTo(5);
        assertThat(line.getVariantId()).isEqualTo(45);
        assertThat(line.getBrandName()).isEqualTo("브랜드A");
        assertThat(line.getProductName()).isEqualTo("반팔티");
        assertThat(line.getSizeLabel()).isEqualTo("L");
        assertThat(line.getQuantity()).isEqualTo(2);
        assertThat(line.getConfirmedAt()).isEqualTo(CONFIRMED_AT);
        assertThat(eligibilities.existsById(second)).isTrue();
    }

    @Test
    void 같은_이벤트를_두_번_받으면_한_번만_처리한다() {
        products.put(45, FakeProductClient.tee());
        OrderConfirmedEvent event = confirmed(UUID.randomUUID(), 7, new OrderConfirmedEvent.Line(nextId(), 45, 1));

        assertThat(handler.handle(event)).isTrue();
        assertThat(handler.handle(event)).isFalse();

        assertThat(products.variantCalls()).isEqualTo(1);
        assertThat(processedCount()).isEqualTo(1);
    }

    @Test
    void 이미_자격이_있는_줄은_넘어간다() {
        products.put(45, FakeProductClient.tee());
        long line = nextId();
        handler.handle(confirmed(UUID.randomUUID(), 7, new OrderConfirmedEvent.Line(line, 45, 1)));

        handler.handle(confirmed(UUID.randomUUID(), 7, new OrderConfirmedEvent.Line(line, 45, 1)));

        assertThat(products.variantCalls()).isEqualTo(1);
        assertThat(eligibilities.count()).isEqualTo(1);
    }

    @Test
    void 부분_취소면_후기가_그대로_보인다() {
        products.put(45, FakeProductClient.tee());
        long line = nextId();
        handler.handle(confirmed(UUID.randomUUID(), 7, new OrderConfirmedEvent.Line(line, 45, 2)));
        long reviewId = insertReview(jdbc, 3, line, null, false);

        handler.handle(cancelled(7, line, 1));

        assertThat(eligibilities.findById(line).orElseThrow().remainingQuantity()).isEqualTo(1);
        assertThat(hidden(reviewId)).isFalse();
    }

    @Test
    void 전부_취소되면_후기를_숨긴다() {
        products.put(45, FakeProductClient.tee());
        long line = nextId();
        handler.handle(confirmed(UUID.randomUUID(), 7, new OrderConfirmedEvent.Line(line, 45, 2)));
        long reviewId = insertReview(jdbc, 3, line, "GOOD", false);

        handler.handle(cancelled(7, line, 1));
        handler.handle(cancelled(7, line, 1));

        assertThat(eligibilities.findById(line).orElseThrow().remainingQuantity()).isZero();
        assertThat(hidden(reviewId)).isTrue();
    }

    @Test
    void 후기_없이_전부_취소돼도_처리된다() {
        products.put(45, FakeProductClient.tee());
        long line = nextId();
        handler.handle(confirmed(UUID.randomUUID(), 7, new OrderConfirmedEvent.Line(line, 45, 1)));

        assertThat(handler.handle(cancelled(7, line, 1))).isTrue();
        assertThat(eligibilities.findById(line).orElseThrow().remainingQuantity()).isZero();
    }

    @Test
    void 자격이_없는_취소는_예외를_던지고_처리_기록도_남기지_않는다() {
        assertThatThrownBy(() -> handler.handle(cancelled(7, nextId(), 1)))
                .isInstanceOf(EligibilityNotFoundException.class);

        assertThat(processedCount()).isZero();
    }

    @Test
    void product가_응답하지_않으면_예외를_던지고_아무것도_남기지_않는다() {
        products.down(true);

        assertThatThrownBy(() -> handler.handle(
                confirmed(UUID.randomUUID(), 7, new OrderConfirmedEvent.Line(nextId(), 45, 1))))
                .isInstanceOf(ProductUnavailableException.class);

        assertThat(processedCount()).isZero();
        assertThat(eligibilities.count()).isZero();
    }
}
