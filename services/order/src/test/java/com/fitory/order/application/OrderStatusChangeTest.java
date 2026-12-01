package com.fitory.order.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.domain.FailureReason;
import com.fitory.order.support.IntegrationTest;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 주문 워크플로의 마지막 단계(주문 상태 액티비티)가 부르는 확정과 실패 처리. */
class OrderStatusChangeTest extends IntegrationTest {

    @Autowired
    OrderService service;

    private Map<String, Object> row(long orderId) {
        return jdbc.sql("SELECT status, failure_reason FROM orders WHERE id = ?").param(orderId).query().singleRow();
    }

    private OffsetDateTime updatedAt(long orderId) {
        return jdbc.sql("SELECT updated_at FROM orders WHERE id = ?").param(orderId)
                .query(OffsetDateTime.class).single();
    }

    @Test
    void 장바구니에서_온_주문을_확정하면_주문한_옵션만_장바구니에서_지운다() {
        long orderId = insertOrder(1, "PROCESSING", true, true, Instant.now(), 101, 102);
        cartItem(1, 101);
        cartItem(1, 102);
        cartItem(1, 103);
        cartItem(2, 101);

        service.markConfirmed(orderId);

        assertThat(row(orderId).get("status")).isEqualTo("CONFIRMED");
        assertThat(cartVariants(1)).containsExactly(103L);
        assertThat(cartVariants(2)).containsExactly(101L);
    }

    @Test
    void 이미_확정된_주문을_다시_확정해도_아무것도_바뀌지_않는다() {
        long orderId = insertOrder(1, "PROCESSING", true, true, Instant.now(), 101, 102);
        service.markConfirmed(orderId);
        OffsetDateTime confirmedAt = updatedAt(orderId);
        // 확정 뒤에 같은 옵션을 다시 담았다
        cartItem(1, 101);

        service.markConfirmed(orderId);

        assertThat(row(orderId).get("status")).isEqualTo("CONFIRMED");
        assertThat(updatedAt(orderId)).isEqualTo(confirmedAt);
        assertThat(cartVariants(1)).containsExactly(101L);
    }

    @Test
    void 바로_구매한_주문을_확정하면_장바구니는_그대로다() {
        long orderId = insertOrder(1, "PROCESSING", false, true, Instant.now(), 101);
        cartItem(1, 101);

        service.markConfirmed(orderId);

        assertThat(row(orderId).get("status")).isEqualTo("CONFIRMED");
        assertThat(cartVariants(1)).containsExactly(101L);
    }

    @Test
    void 실패로_바꾸면_사유를_남기고_두_번째는_아무것도_하지_않는다() {
        long orderId = insertOrder(1, "PROCESSING", true, true, Instant.now(), 101);
        cartItem(1, 101);

        service.markFailed(orderId, FailureReason.TIMEOUT);
        OffsetDateTime failedAt = updatedAt(orderId);
        service.markFailed(orderId, FailureReason.TIMEOUT);

        Map<String, Object> row = row(orderId);
        assertThat(row.get("status")).isEqualTo("FAILED");
        assertThat(row.get("failure_reason")).isEqualTo("TIMEOUT");
        assertThat(updatedAt(orderId)).isEqualTo(failedAt);
        assertThat(cartVariants(1)).containsExactly(101L);
    }
}
