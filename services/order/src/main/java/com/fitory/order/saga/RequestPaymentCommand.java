package com.fitory.order.saga;

public record RequestPaymentCommand(long orderId, int amount) {
}
