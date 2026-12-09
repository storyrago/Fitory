package com.fitory.order.saga;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/** 승인된 취소 한 건. 워크플로 번호는 cancel-{취소 번호}다. */
@WorkflowInterface
public interface CancelOrderWorkflow {

    @WorkflowMethod
    void cancelOrder(CancelOrderInput input);
}
