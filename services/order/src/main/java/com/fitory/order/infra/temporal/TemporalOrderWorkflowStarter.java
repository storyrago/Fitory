package com.fitory.order.infra.temporal;

import com.fitory.order.application.OrderWorkflowStarter;
import com.fitory.order.domain.Order;
import com.fitory.order.infra.SagaProperties;
import com.fitory.order.saga.PlaceOrderInput;
import com.fitory.order.saga.PlaceOrderWorkflow;
import com.fitory.order.saga.PlaceOrderWorkflowImpl;
import com.fitory.order.saga.ReserveStockCommand;
import io.temporal.api.enums.v1.WorkflowIdReusePolicy;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowExecutionAlreadyStarted;
import io.temporal.client.WorkflowOptions;
import org.springframework.stereotype.Component;

@Component
public class TemporalOrderWorkflowStarter implements OrderWorkflowStarter {

    private final WorkflowClient client;
    private final SagaProperties saga;

    public TemporalOrderWorkflowStarter(WorkflowClient client, SagaProperties saga) {
        this.client = client;
        this.saga = saga;
    }

    public static String workflowId(long orderId) {
        return "place-order-" + orderId;
    }

    /**
     * 같은 번호의 워크플로가 이미 있으면(끝난 것 포함) Temporal이 거절한다. 이미 시작된 것이므로 성공으로 본다.
     * 재사용을 허용하면 끝난 주문의 사가가 다시 실행될 수 있다.
     */
    @Override
    public void start(Order order) {
        PlaceOrderWorkflow workflow = client.newWorkflowStub(PlaceOrderWorkflow.class, WorkflowOptions.newBuilder()
                .setTaskQueue(PlaceOrderWorkflowImpl.TASK_QUEUE)
                .setWorkflowId(workflowId(order.getId()))
                .setWorkflowIdReusePolicy(WorkflowIdReusePolicy.WORKFLOW_ID_REUSE_POLICY_REJECT_DUPLICATE)
                .build());
        PlaceOrderInput input = new PlaceOrderInput(order.getId(), order.getTotalAmount(),
                order.getLines().stream()
                        .map(l -> new ReserveStockCommand.Line(l.getVariantId(), l.getQuantity()))
                        .toList(),
                saga.toTimeouts());
        try {
            WorkflowClient.start(workflow::placeOrder, input);
        } catch (WorkflowExecutionAlreadyStarted e) {
            // 이미 시작됨
        }
    }
}
