package com.fitory.ranking.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ViewRequest(@NotNull(message = "상품 번호를 보내 주세요.") @Positive(message = "상품 번호를 확인해 주세요.") Long productId) {
}
