package com.fitory.order.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ChangeQuantityRequest(
        @NotNull @Min(value = 1, message = "수량은 1~10이어야 합니다.") @Max(value = 10, message = "수량은 1~10이어야 합니다.") Integer quantity) {
}
