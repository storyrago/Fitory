package com.fitory.order.domain;

/** 사용자가 보는 주문 상태. 사가의 진행 단계는 Temporal이 따로 기록한다. */
public enum OrderStatus {
    PROCESSING, CONFIRMED, FAILED
}
