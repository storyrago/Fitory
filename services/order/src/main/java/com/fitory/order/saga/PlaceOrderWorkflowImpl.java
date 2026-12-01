package com.fitory.order.saga;

import com.fitory.order.domain.FailureReason;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.failure.ActivityFailure;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Workflow;
import java.time.Duration;

/**
 * 재고 차감 → 결제 → 확정. 실패하면 거꾸로 되돌린다(설계서 7.1).
 *
 * order가 재시작하면 Temporal이 이 코드를 처음부터 다시 실행하고, 이미 끝난 액티비티는 기록된 결과를 돌려준다.
 * 그래서 이 코드는 현재 시각, 무작위 값, DB, HTTP를 직접 쓰지 않는다. 필요한 값은 입력과 액티비티로만 받는다.
 */
@WorkflowImpl(taskQueues = PlaceOrderWorkflowImpl.TASK_QUEUE)
public class PlaceOrderWorkflowImpl implements PlaceOrderWorkflow {

    public static final String TASK_QUEUE = "order";
    static final String PRODUCT_QUEUE = "product";
    static final String PAYMENT_QUEUE = "payment";

    private static final Duration UNDO_ATTEMPT_TIMEOUT = Duration.ofSeconds(10);

    @Override
    public void placeOrder(PlaceOrderInput in) {
        SagaTimeouts t = in.timeouts();
        long orderId = in.orderId();
        StockActivities stock = Workflow.newActivityStub(StockActivities.class, tryWithin(PRODUCT_QUEUE, t.stockMillis()));
        PaymentActivities payment = Workflow.newActivityStub(PaymentActivities.class, tryWithin(PAYMENT_QUEUE, t.paymentMillis()));
        StockActivities stockUndo = Workflow.newActivityStub(StockActivities.class, untilDone(PRODUCT_QUEUE, t));
        PaymentActivities paymentUndo = Workflow.newActivityStub(PaymentActivities.class, untilDone(PAYMENT_QUEUE, t));
        OrderActivities order = Workflow.newActivityStub(OrderActivities.class, untilDone(TASK_QUEUE, t));

        ReserveStockResult reserved;
        try {
            reserved = stock.reserveStock(new ReserveStockCommand(orderId, in.lines()));
        } catch (ActivityFailure e) {
            // 응답이 없다는 것은 차감이 안 됐다는 뜻이 아니다. 되돌리기를 부른다. 뺀 기록이 없으면 product가 아무것도 하지 않는다
            order.markFailed(orderId, FailureReason.TIMEOUT);
            stockUndo.restoreStock(orderId);
            return;
        }
        if (!reserved.reserved()) {
            order.markFailed(orderId, FailureReason.OUT_OF_STOCK);
            return;
        }

        PaymentResult paid;
        try {
            paid = payment.requestPayment(new RequestPaymentCommand(orderId, in.totalAmount()));
        } catch (ActivityFailure e) {
            // 결제가 됐는지 모른다. 결제 취소를 먼저 끝내고 재고를 되돌린다.
            // 동시에 하면 결제 취소가 막힌 채 재고가 풀려 팔릴 수 있다
            order.markFailed(orderId, FailureReason.TIMEOUT);
            paymentUndo.cancelPayment(orderId);
            stockUndo.restoreStock(orderId);
            return;
        }
        if (!paid.approved()) {
            order.markFailed(orderId, FailureReason.PAYMENT_DECLINED);
            stockUndo.restoreStock(orderId);
            return;
        }

        order.markConfirmed(orderId);
    }

    /** 정해진 시간 안에서만 시도한다. 일시 오류는 그 안에서 다시 시도하고, 시간이 지나면 실패로 본다. */
    private static ActivityOptions tryWithin(String queue, long timeoutMillis) {
        return ActivityOptions.newBuilder()
                .setTaskQueue(queue)
                .setScheduleToCloseTimeout(Duration.ofMillis(timeoutMillis))
                .setRetryOptions(RetryOptions.newBuilder()
                        .setInitialInterval(Duration.ofSeconds(1))
                        .setBackoffCoefficient(2)
                        .build())
                .build();
    }

    /** 되돌리기와 주문 상태 변경은 포기하지 않는다. 서비스가 꺼져 있으면 대기열에서 기다렸다가 살아나면 처리된다. */
    private static ActivityOptions untilDone(String queue, SagaTimeouts t) {
        return ActivityOptions.newBuilder()
                .setTaskQueue(queue)
                .setStartToCloseTimeout(UNDO_ATTEMPT_TIMEOUT)
                .setRetryOptions(RetryOptions.newBuilder()
                        .setInitialInterval(Duration.ofSeconds(1))
                        .setBackoffCoefficient(2)
                        .setMaximumInterval(Duration.ofMillis(t.maxRetryIntervalMillis()))
                        .setMaximumAttempts(0)
                        .build())
                .build();
    }
}
