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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class OrderEventHandlerTest extends IntegrationTest {

    private static final Instant CONFIRMED_AT = Instant.parse("2026-12-11T10:00:00Z");

    @Autowired
    OrderEventHandler handler;

    @Autowired
    ReviewEligibilityRepository eligibilities;

    @Autowired
    PlatformTransactionManager txManager;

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
    void 고치는_중에_취소로_숨겨도_고친_내용을_되돌리지_않는다() throws Exception {
        products.put(45, FakeProductClient.tee());
        long line = nextId();
        handler.handle(confirmed(UUID.randomUUID(), 7, new OrderConfirmedEvent.Line(line, 45, 1)));
        long reviewId = insertReview(jdbc, 3, line, "GOOD", false);

        // 수정 쪽이 후기 행을 잠근 채로 있고, 그 사이 취소 처리가 시작된다
        new TransactionTemplate(txManager).executeWithoutResult(status -> {
            jdbc.sql("SELECT id FROM reviews WHERE id = ? FOR UPDATE").param(reviewId).query(Long.class).single();
            CompletableFuture<Boolean> cancel = CompletableFuture.supplyAsync(() -> handler.handle(cancelled(7, line, 1)));
            waitUntilBlockedOnLock();
            jdbc.sql("UPDATE reviews SET rating = 1, content = '고친 뒤의 후기입니다 정말로', fit = 'TIGHT', "
                    + "updated_at = now() + interval '1 minute' WHERE id = ?").param(reviewId).update();
            // 이 트랜잭션이 커밋되어야 취소 처리가 끝나므로, 끝나기를 기다리는 일은 커밋 뒤로 미룬다
            pending = cancel;
        });
        assertThat(pending.get(10, TimeUnit.SECONDS)).isTrue();

        var row = jdbc.sql("SELECT hidden, rating, content, fit FROM reviews WHERE id = ?").param(reviewId)
                .query((rs, n) -> rs.getBoolean(1) + "|" + rs.getInt(2) + "|" + rs.getString(3) + "|" + rs.getString(4))
                .single();
        assertThat(row).isEqualTo("true|1|고친 뒤의 후기입니다 정말로|TIGHT");
    }

    private volatile CompletableFuture<Boolean> pending;

    private void waitUntilBlockedOnLock() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            long waiting = jdbc.sql("SELECT count(*) FROM pg_locks WHERE NOT granted").query(Long.class).single();
            if (waiting > 0) {
                return;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("취소 처리가 잠금을 기다리는 상태가 되지 않았습니다");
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
