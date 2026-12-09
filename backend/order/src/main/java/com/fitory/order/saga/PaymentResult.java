package com.fitory.order.saga;

public record PaymentResult(boolean approved, String declineReason) {
}
