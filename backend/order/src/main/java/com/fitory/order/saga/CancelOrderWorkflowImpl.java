package com.fitory.order.saga;

import static com.fitory.order.saga.SagaActivityOptions.PAYMENT_QUEUE;
import static com.fitory.order.saga.SagaActivityOptions.PRODUCT_QUEUE;
import static com.fitory.order.saga.SagaActivityOptions.untilDone;

import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Workflow;

/**
 * 환불 → 재고 복구 → 완료(설계서 7장). 모든 단계를 끝날 때까지 재시도한다.
 * 환불을 먼저 끝낸다. 환불이 막혀 있는 동안 재고가 풀려 다시 팔리는 일이 없게 한다.
 * 액티비티가 nonRetryable로 실패하면(기록과 맞지 않는 요청) 워크플로는 실패로 끝나고 취소 건은 APPROVED로 남는다.
 */
@WorkflowImpl(taskQueues = PlaceOrderWorkflowImpl.TASK_QUEUE)
public class CancelOrderWorkflowImpl implements CancelOrderWorkflow {

    @Override
    public void cancelOrder(CancelOrderInput in) {
        long retry = in.maxRetryIntervalMillis();
        PaymentActivities payment = Workflow.newActivityStub(PaymentActivities.class, untilDone(PAYMENT_QUEUE, retry));
        StockActivities stock = Workflow.newActivityStub(StockActivities.class, untilDone(PRODUCT_QUEUE, retry));
        OrderActivities order = Workflow.newActivityStub(OrderActivities.class,
                untilDone(PlaceOrderWorkflowImpl.TASK_QUEUE, retry));

        if (in.refundAmount() > 0) {
            payment.refundPayment(new RefundPaymentCommand(in.cancellationId(), in.orderId(), in.refundAmount()));
        }
        stock.restoreStockForCancellation(
                new RestoreStockForCancellationCommand(in.cancellationId(), in.orderId(), in.lines()));
        order.markCancellationCompleted(in.cancellationId());
    }
}
