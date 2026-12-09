package com.fitory.order.infra.temporal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderRepository;
import com.fitory.order.support.IntegrationTest;
import io.temporal.client.WorkflowClient;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 실제 구현으로 Spring의 Temporal 테스트 서버에 워크플로를 시작한다. product와 payment는 가짜 참여자가 맡는다. */
class TemporalOrderWorkflowStarterTest extends IntegrationTest {

    @Autowired
    TemporalOrderWorkflowStarter workflows;

    @Autowired
    WorkflowClient client;

    @Autowired
    OrderRepository orders;

    @BeforeEach
    void setUp() {
        useFreshOrderIds();
    }

    private Order order() {
        long id = insertOrder(1, "PROCESSING", false, true, Instant.now(), 101, 102);
        return orders.findWithLinesById(id).orElseThrow();
    }

    private void awaitCompleted(long orderId) throws Exception {
        client.newUntypedWorkflowStub(TemporalOrderWorkflowStarter.workflowId(orderId))
                .getResult(10, TimeUnit.SECONDS, Void.class);
    }

    private String status(long orderId) {
        return jdbc.sql("SELECT status FROM orders WHERE id = ?").param(orderId).query(String.class).single();
    }

    @Test
    void 워크플로_번호는_주문_번호로_만든다() {
        assertThat(TemporalOrderWorkflowStarter.workflowId(42)).isEqualTo("place-order-42");
    }

    @Test
    void 주문_워크플로를_시작한다() throws Exception {
        Order order = order();

        workflows.start(order);

        awaitCompleted(order.getId());
        assertThat(fakeStock.reserved()).containsExactly(order.getId());
        assertThat(fakePayment.requested()).containsExactly(order.getId());
        assertThat(status(order.getId())).isEqualTo("CONFIRMED");
    }

    @Test
    void 같은_주문을_다시_시작해도_예외_없이_한_번만_실행한다() throws Exception {
        Order order = order();

        workflows.start(order);
        assertThatCode(() -> workflows.start(order)).doesNotThrowAnyException();
        awaitCompleted(order.getId());
        // 끝난 워크플로도 같은 번호로 다시 실행하지 않는다
        assertThatCode(() -> workflows.start(order)).doesNotThrowAnyException();

        assertThat(fakeStock.reserved()).containsExactly(order.getId());
        assertThat(fakePayment.requested()).containsExactly(order.getId());
    }
}
