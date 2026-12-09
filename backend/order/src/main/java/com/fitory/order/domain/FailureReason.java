package com.fitory.order.domain;

/** TIMEOUT은 응답이 없었거나 결과를 알 수 없는 실패다. 결제가 되었을 수 있어 되돌리기를 실행한다. */
public enum FailureReason {
    OUT_OF_STOCK, PAYMENT_DECLINED, TIMEOUT
}
