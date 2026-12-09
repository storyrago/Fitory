package com.fitory.payment.domain;

/** CANCELLED_BEFORE_PAY는 결제보다 취소가 먼저 처리된 경우다. 뒤늦게 끝난 결제는 이 기록을 보고 결제하지 않는다. */
public enum PaymentStatus {
    PAID, DECLINED, REFUNDED, CANCELLED_BEFORE_PAY
}
