package com.fitory.order.application;

import com.fitory.order.domain.Order;

/** 주문 워크플로를 시작하는 경계(Temporal). 이미 시작된 주문이면 예외 없이 끝난다. 실패하면 예외를 던진다. */
public interface OrderWorkflowStarter {

    void start(Order order);
}
