package com.fitory.order.saga;

public record RefundPaymentCommand(long cancellationId, long orderId, int amount) {
}
