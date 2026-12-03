package com.fitory.payment.application;

/** 환불 요청이 결제 기록과 맞지 않는다. 다시 시도해도 같으므로 재시도하지 않는다. */
public class RefundRejectedException extends RuntimeException {

    public RefundRejectedException(String message) {
        super(message);
    }
}
