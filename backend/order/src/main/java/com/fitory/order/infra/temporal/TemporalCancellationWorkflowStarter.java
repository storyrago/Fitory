package com.fitory.order.infra.temporal;

import com.fitory.order.application.CancellationWorkflowStarter;
import com.fitory.order.domain.OrderCancellation;
import com.fitory.order.infra.SagaProperties;
import com.fitory.order.saga.CancelOrderInput;
import com.fitory.order.saga.CancelOrderWorkflow;
import com.fitory.order.saga.PlaceOrderWorkflowImpl;
import com.fitory.order.saga.RestoreStockForCancellationCommand;
import io.temporal.api.enums.v1.WorkflowIdReusePolicy;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import org.springframework.stereotype.Component;

@Component
public class TemporalCancellationWorkflowStarter implements CancellationWorkflowStarter {

    private final WorkflowClient client;
    private final SagaProperties saga;

    public TemporalCancellationWorkflowStarter(WorkflowClient client, SagaProperties saga) {
        this.client = client;
        this.saga = saga;
    }

    public static String workflowId(long cancellationId) {
        return "cancel-" + cancellationId;
    }

    /** 취소 건마다 번호가 달라 REJECT_DUPLICATE를 그대로 쓴다. 한 주문의 동시 진행은 DB가 막는다. */
    @Override
    public void start(OrderCancellation c) {
        CancelOrderWorkflow workflow = client.newWorkflowStub(CancelOrderWorkflow.class, WorkflowOptions.newBuilder()
                .setTaskQueue(PlaceOrderWorkflowImpl.TASK_QUEUE)
                .setWorkflowId(workflowId(c.getId()))
                .setWorkflowIdReusePolicy(WorkflowIdReusePolicy.WORKFLOW_ID_REUSE_POLICY_REJECT_DUPLICATE)
                .build());
        CancelOrderInput input = new CancelOrderInput(c.getId(), c.getOrderId(), c.getRefundAmount(),
                c.getLines().stream()
                        .map(l -> new RestoreStockForCancellationCommand.Line(l.getVariantId(), l.getQuantity()))
                        .toList(),
                saga.maxRetryInterval().toMillis());
        WorkflowStarts.startWithin(saga.startTimeout(), () -> WorkflowClient.start(workflow::cancelOrder, input));
    }
}
