package com.fitory.order.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 저장은 됐는데 워크플로를 시작하지 못한 주문을 다시 시작한다. */
class WorkflowStartRecoveryTest extends IntegrationTest {

    @Autowired
    OrderService service;

    private long oldPending;
    private long newPending;
    private long oldConfirmed;

    @BeforeEach
    void setUp() {
        Instant now = Instant.now();
        oldPending = insertOrder(1, "PROCESSING", false, false, now.minusSeconds(10), 101);
        newPending = insertOrder(1, "PROCESSING", false, false, now.minusSeconds(1), 101);
        oldConfirmed = insertOrder(1, "CONFIRMED", false, false, now.minusSeconds(10), 101);
    }

    private boolean workflowStarted(long orderId) {
        return jdbc.sql("SELECT workflow_started FROM orders WHERE id = ?").param(orderId)
                .query(Boolean.class).single();
    }

    @Test
    void 오래된_처리_중_주문만_다시_시작한다() {
        int started = service.retryWorkflowStarts(Duration.ofSeconds(5));

        assertThat(started).isEqualTo(1);
        assertThat(starter.started()).containsExactly(oldPending);
        assertThat(workflowStarted(oldPending)).isTrue();
        assertThat(workflowStarted(newPending)).isFalse();
        assertThat(workflowStarted(oldConfirmed)).isFalse();
    }

    @Test
    void 다시_시작하지_못하면_다음_기회를_위해_그대로_둔다() {
        starter.failNext(true);

        int started = service.retryWorkflowStarts(Duration.ofSeconds(5));

        assertThat(started).isZero();
        assertThat(starter.started()).isEmpty();
        assertThat(workflowStarted(oldPending)).isFalse();
    }
}
