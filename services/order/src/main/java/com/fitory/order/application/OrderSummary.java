package com.fitory.order.application;

import com.fitory.order.domain.FailureReason;
import com.fitory.order.domain.OrderStatus;
import java.time.Instant;

public record OrderSummary(long id, OrderStatus status, FailureReason failureReason, int totalAmount,
                           Instant createdAt, String firstProductName, int lineCount, boolean partiallyCancelled) {
}
