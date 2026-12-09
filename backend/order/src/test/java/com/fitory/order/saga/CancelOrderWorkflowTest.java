package com.fitory.order.saga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowFailedException;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.worker.Worker;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** 승인된 취소 한 건의 흐름. Spring 없이 Temporal 테스트 환경에서 가짜 액티비티로 돌린다. */
class CancelOrderWorkflowTest {

    private TestWorkflowEnvironment env;
    private FakeParticipants fakes;

    @BeforeEach
    void setUp() {
        env = TestWorkflowEnvironment.newInstance();
        fakes = new FakeParticipants();
        Worker order = env.newWorker(PlaceOrderWorkflowImpl.TASK_QUEUE);
        order.registerWorkflowImplementationTypes(CancelOrderWorkflowImpl.class);
        order.registerActivitiesImplementations(fakes.order);
        env.newWorker("product").registerActivitiesImplementations(fakes.stock);
        env.newWorker("payment").registerActivitiesImplementations(fakes.payment);
        env.start();
    }

    @AfterEach
    void tearDown() {
        env.close();
    }

    private void cancelOrder(int refundAmount) {
        CancelOrderWorkflow workflow = env.getWorkflowClient().newWorkflowStub(CancelOrderWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(PlaceOrderWorkflowImpl.TASK_QUEUE)
                        .setWorkflowId("cancel-100")
                        .build());
        WorkflowClient.start(workflow::cancelOrder, new CancelOrderInput(100, 1, refundAmount,
                List.of(new RestoreStockForCancellationCommand.Line(10, 1)), 1_000));
        WorkflowStub.fromTyped(workflow).getResult(Void.class);
    }

    @Test
    void W1_환불하고_재고를_되돌리고_완료한다() {
        cancelOrder(27000);

        assertThat(fakes.calls()).containsExactly(
                "refundPayment", "restoreStockForCancellation", "markCancellationCompleted");
    }

    @Test
    void W2_환불액이_0이면_환불을_부르지_않는다() {
        cancelOrder(0);

        assertThat(fakes.calls()).containsExactly("restoreStockForCancellation", "markCancellationCompleted");
    }

    @Test
    void W3_환불이_일시적으로_실패하면_성공할_때까지_다시_시도한_뒤_재고를_되돌린다() {
        fakes.payment.refundFailures = 2;

        cancelOrder(27000);

        assertThat(fakes.payment.refundAttempts.get()).isEqualTo(3);
        assertThat(fakes.calls()).containsExactly(
                "refundPayment", "restoreStockForCancellation", "markCancellationCompleted");
    }

    @Test
    void W4_환불이_거부되면_워크플로가_실패로_끝나고_뒤_단계는_하지_않는다() {
        fakes.payment.refundRejected = true;

        assertThatThrownBy(() -> cancelOrder(27000)).isInstanceOf(WorkflowFailedException.class);

        assertThat(fakes.payment.refundAttempts.get()).isEqualTo(1);
        assertThat(fakes.calls()).doesNotContain("restoreStockForCancellation", "markCancellationCompleted");
    }
}
