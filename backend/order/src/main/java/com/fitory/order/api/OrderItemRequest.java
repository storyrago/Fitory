package com.fitory.order.api;

import com.fitory.order.application.OrderItemInput;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemRequest(
        @NotNull @Positive Long variantId,
        @NotNull @Min(value = 1, message = "수량은 1~10이어야 합니다.") @Max(value = 10, message = "수량은 1~10이어야 합니다.") Integer quantity) {

    OrderItemInput toInput() {
        return new OrderItemInput(variantId, quantity);
    }
}
