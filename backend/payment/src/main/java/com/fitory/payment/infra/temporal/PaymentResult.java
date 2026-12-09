package com.fitory.payment.infra.temporal;

/** 결제 거절은 예외가 아니라 결과다. 다시 시도해도 같으므로 Temporal이 재시도하지 않게 값으로 돌려준다. */
public record PaymentResult(boolean approved, String declineReason) {
}
