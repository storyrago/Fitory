package com.fitory.payment.infra.temporal;

public record RefundPaymentCommand(long cancellationId, long orderId, int amount) {
}
