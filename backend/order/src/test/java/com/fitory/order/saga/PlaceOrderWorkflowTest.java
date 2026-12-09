package com.fitory.order.saga;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.saga.FakeParticipants.Behavior;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import io.temporal.testing.TestWorkflowEnvironment;
import io.temporal.testing.WorkflowReplayer;
import io.temporal.worker.Worker;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 주문 사가의 흐름. Spring 없이 Temporal 테스트 환경에서 가짜 product, payment, order 액티비티로 돌린다.
 * 테스트 환경은 액티비티가 실행되는 동안 시간을 건너뛰지 못한다. 그래서 응답 없음 시나리오는 시간 초과를 1초로 짧게 준다.
 */
class PlaceOrderWorkflowTest {

    private static final long ORDER_ID = 1;
    private static final SagaTimeouts NORMAL = new SagaTimeouts(60_000, 60_000, 1_000);
    private static final SagaTimeouts SHORT = new SagaTimeouts(1_000, 1_000, 1_000);

    private TestWorkflowEnvironment env;
    private FakeParticipants fakes;

    @BeforeEach
    void setUp() {
        env = TestWorkflowEnvironment.newInstance();
        fakes = new FakeParticipants();
        Worker order = env.newWorker(PlaceOrderWorkflowImpl.TASK_QUEUE);
        order.registerWorkflowImplementationTypes(PlaceOrderWorkflowImpl.class);
        order.registerActivitiesImplementations(fakes.order);
        env.newWorker("product").registerActivitiesImplementations(fakes.stock);
        env.newWorker("payment").registerActivitiesImplementations(fakes.payment);
        env.start();
    }

    @AfterEach
    void tearDown() {
        env.close();
    }

    private String placeOrder(SagaTimeouts timeouts) {
        String workflowId = "place-order-" + ORDER_ID;
        PlaceOrderWorkflow workflow = env.getWorkflowClient().newWorkflowStub(PlaceOrderWorkflow.class,
                WorkflowOptions.newBuilder()
                        .setTaskQueue(PlaceOrderWorkflowImpl.TASK_QUEUE)
                        .setWorkflowId(workflowId)
                        .build());
        WorkflowClient.start(workflow::placeOrder, new PlaceOrderInput(ORDER_ID, 79800,
                List.of(new ReserveStockCommand.Line(10, 2)), timeouts));
        WorkflowStub.fromTyped(workflow).getResult(Void.class);
        return workflowId;
    }

    @Test
    void W1_재고와_결제가_되면_주문을_확정한다() {
        placeOrder(NORMAL);

        assertThat(fakes.calls()).containsExactly("reserveStock", "requestPayment", "markConfirmed");
    }

    @Test
    void W2_재고가_부족하면_결제도_되돌리기도_없이_실패로_끝낸다() {
        fakes.stock.reserve = Behavior.REJECT;

        placeOrder(NORMAL);

        assertThat(fakes.calls()).containsExactly("reserveStock", "markFailed:OUT_OF_STOCK");
    }

    @Test
    void W3_결제가_거절되면_재고만_되돌린다() {
        fakes.payment.request = Behavior.REJECT;

        placeOrder(NORMAL);

        assertThat(fakes.calls()).containsExactly(
                "reserveStock", "requestPayment", "markFailed:PAYMENT_DECLINED", "restoreStock");
    }

    @Test
    void W4_결제_응답이_없으면_결제_취소가_끝난_뒤에_재고를_되돌린다() {
        fakes.payment.request = Behavior.NO_RESPONSE;
        fakes.payment.cancelFailures = 2;

        placeOrder(SHORT);

        assertThat(fakes.calls()).containsExactly(
                "reserveStock", "requestPayment", "markFailed:TIMEOUT", "cancelPayment", "restoreStock");
        assertThat(fakes.payment.cancelAttempts).hasValue(3);
    }

    @Test
    void W5_재고_응답이_없으면_결제_없이_재고_되돌리기를_부른다() {
        fakes.stock.reserve = Behavior.NO_RESPONSE;

        placeOrder(SHORT);

        assertThat(fakes.calls()).containsExactly("reserveStock", "markFailed:TIMEOUT", "restoreStock");
    }

    @Test
    void W6_재고_되돌리기는_성공할_때까지_다시_시도한다() {
        fakes.payment.request = Behavior.REJECT;
        fakes.stock.restoreFailures = 3;

        placeOrder(NORMAL);

        assertThat(fakes.calls()).containsExactly(
                "reserveStock", "requestPayment", "markFailed:PAYMENT_DECLINED", "restoreStock");
        assertThat(fakes.stock.restoreAttempts).hasValue(4);
    }

    @Test
    void W7_재고_차감의_일시_오류는_다시_시도해_확정까지_간다() {
        fakes.stock.reserveFailures = 1;

        placeOrder(NORMAL);

        assertThat(fakes.calls()).containsExactly("reserveStock", "requestPayment", "markConfirmed");
        assertThat(fakes.stock.reserveAttempts).hasValue(2);
    }

    @Test
    void W8_기록으로_다시_실행해도_같은_결정을_내린다() throws Exception {
        fakes.payment.request = Behavior.REJECT;
        String workflowId = placeOrder(NORMAL);

        WorkflowReplayer.replayWorkflowExecution(
                env.getWorkflowClient().fetchHistory(workflowId), PlaceOrderWorkflowImpl.class);
    }
}
