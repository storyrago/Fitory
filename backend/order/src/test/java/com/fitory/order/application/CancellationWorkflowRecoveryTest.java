package com.fitory.order.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.domain.CancelReason;
import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient.Res;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 승인은 됐는데 워크플로를 시작하지 못한 취소를 다시 시작한다. */
class CancellationWorkflowRecoveryTest extends IntegrationTest {

    @Autowired
    CancellationService service;

    private long id;

    @BeforeEach
    void setUp() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
        id = service.request(1, orderId, new CancelCommand(
                List.of(new CancelLineInput(lineIds(orderId).getFirst(), 1)), CancelReason.CHANGED_MIND, null)).getId();
        cancellationStarter.failNext(true);
        Res r = adminClient().post("/api/admin/cancellations/" + id + "/approve", null);
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("status").asString()).isEqualTo("APPROVED");
    }

    private boolean workflowStarted() {
        return jdbc.sql("SELECT workflow_started FROM order_cancellations WHERE id = ?").param(id)
                .query(Boolean.class).single();
    }

    private void decidedSecondsAgo(int seconds) {
        jdbc.sql("UPDATE order_cancellations SET decided_at = now() - make_interval(secs => ?) WHERE id = ?")
                .params(seconds, id).update();
    }

    @Test
    void C14_시작하지_못한_승인은_오래되면_다시_시작한다() {
        assertThat(workflowStarted()).isFalse();
        assertThat(cancellationStarter.started()).isEmpty();
        decidedSecondsAgo(10);

        int started = service.retryWorkflowStarts(Duration.ofSeconds(5));

        assertThat(started).isEqualTo(1);
        assertThat(cancellationStarter.started()).containsExactly(id);
        assertThat(workflowStarted()).isTrue();
        assertThat(service.retryWorkflowStarts(Duration.ofSeconds(5))).isZero();
    }

    @Test
    void C14b_승인한_지_얼마_안_됐으면_기다린다() {
        decidedSecondsAgo(1);

        assertThat(service.retryWorkflowStarts(Duration.ofSeconds(5))).isZero();
        assertThat(cancellationStarter.started()).isEmpty();
        assertThat(workflowStarted()).isFalse();
    }
}
