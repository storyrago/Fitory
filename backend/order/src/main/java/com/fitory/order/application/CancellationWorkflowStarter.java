package com.fitory.order.application;

import com.fitory.order.domain.OrderCancellation;

/** 취소 워크플로를 시작하는 경계(Temporal). 이미 시작된 취소면 예외 없이 끝난다. 실패하면 예외를 던진다. */
public interface CancellationWorkflowStarter {

    void start(OrderCancellation cancellation);
}
