package com.fitory.order.infra.temporal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.fitory.order.application.CancelCommand;
import com.fitory.order.application.CancelLineInput;
import com.fitory.order.application.CancellationService;
import com.fitory.order.domain.CancelReason;
import com.fitory.order.domain.OrderCancellation;
import com.fitory.order.domain.OrderCancellationRepository;
import com.fitory.order.saga.RefundPaymentCommand;
import com.fitory.order.saga.RestoreStockForCancellationCommand;
import com.fitory.order.support.IntegrationTest;
import io.temporal.client.WorkflowClient;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 실제 구현으로 Spring의 Temporal 테스트 서버에 취소 워크플로를 시작한다. product와 payment는 가짜 참여자가 맡는다. */
class TemporalCancellationWorkflowStarterTest extends IntegrationTest {

    @Autowired
    TemporalCancellationWorkflowStarter workflows;

    @Autowired
    CancellationService service;

    @Autowired
    OrderCancellationRepository cancellations;

    @Autowired
    WorkflowClient client;

    @BeforeEach
    void setUp() {
        useFreshCancellationIds();
    }

    /** 30,000원 × 2개 주문에서 1개 취소를 신청하고 SQL로 승인 상태로 바꾼다. */
    private OrderCancellation approved() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
        long id = service.request(1, orderId, new CancelCommand(
                List.of(new CancelLineInput(lineIds(orderId).getFirst(), 1)), CancelReason.CHANGED_MIND, null)).getId();
        jdbc.sql("UPDATE order_cancellations SET status = 'APPROVED', decided_at = now() WHERE id = ?")
                .param(id).update();
        return cancellations.findWithLinesById(id).orElseThrow();
    }

    private void awaitCompleted(long cancellationId) throws Exception {
        client.newUntypedWorkflowStub(TemporalCancellationWorkflowStarter.workflowId(cancellationId))
                .getResult(10, TimeUnit.SECONDS, Void.class);
    }

    private String status(long cancellationId) {
        return jdbc.sql("SELECT status FROM order_cancellations WHERE id = ?").param(cancellationId)
                .query(String.class).single();
    }

    @Test
    void 워크플로_번호는_취소_번호로_만든다() {
        assertThat(TemporalCancellationWorkflowStarter.workflowId(42)).isEqualTo("cancel-42");
    }

    @Test
    void 취소_워크플로를_시작한다() throws Exception {
        OrderCancellation c = approved();

        workflows.start(c);

        awaitCompleted(c.getId());
        assertThat(fakePayment.refunded()).containsExactly(new RefundPaymentCommand(c.getId(), c.getOrderId(), 27000));
        assertThat(fakeStock.restoredForCancellation()).containsExactly(new RestoreStockForCancellationCommand(
                c.getId(), c.getOrderId(), List.of(new RestoreStockForCancellationCommand.Line(101, 1))));
        assertThat(status(c.getId())).isEqualTo("COMPLETED");
    }

    @Test
    void 같은_취소를_다시_시작해도_예외_없이_한_번만_실행한다() throws Exception {
        OrderCancellation c = approved();

        workflows.start(c);
        assertThatCode(() -> workflows.start(c)).doesNotThrowAnyException();
        awaitCompleted(c.getId());
        // 끝난 워크플로도 같은 번호로 다시 실행하지 않는다
        assertThatCode(() -> workflows.start(c)).doesNotThrowAnyException();

        assertThat(fakePayment.refunded()).hasSize(1);
        assertThat(fakeStock.restoredForCancellation()).hasSize(1);
    }
}
