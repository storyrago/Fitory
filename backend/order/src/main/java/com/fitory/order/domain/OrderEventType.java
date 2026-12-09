package com.fitory.order.domain;

/** order-events 토픽의 이벤트 종류. 값이 받는 쪽과의 약속이다. */
public enum OrderEventType {
    ORDER_CONFIRMED, ORDER_CANCELLATION_COMPLETED
}
