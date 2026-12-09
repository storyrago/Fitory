package com.fitory.payment.infra.temporal;

public record RequestPaymentCommand(long orderId, int amount) {
}
