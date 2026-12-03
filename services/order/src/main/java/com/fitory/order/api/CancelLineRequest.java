package com.fitory.order.api;

import com.fitory.order.application.CancelLineInput;
import jakarta.validation.constraints.NotNull;

/** 수량 범위는 서비스가 신청 가능 수량과 함께 검사한다(CANCEL_QUANTITY_EXCEEDED). */
public record CancelLineRequest(@NotNull Long orderLineId, @NotNull Integer quantity) {

    CancelLineInput toInput() {
        return new CancelLineInput(orderLineId, quantity);
    }
}
