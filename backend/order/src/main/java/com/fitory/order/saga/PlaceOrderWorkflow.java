package com.fitory.order.saga;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

/** 주문 사가. 워크플로 번호는 place-order-{주문 번호}다. */
@WorkflowInterface
public interface PlaceOrderWorkflow {

    @WorkflowMethod
    void placeOrder(PlaceOrderInput input);
}
