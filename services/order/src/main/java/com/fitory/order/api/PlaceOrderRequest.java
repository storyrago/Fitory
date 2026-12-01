package com.fitory.order.api;

import com.fitory.order.application.PlaceOrderCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** expectedTotalAmount는 화면에 보였던 결제 금액이다. 결제는 이 값이 아니라 서버가 다시 계산한 금액으로 한다. */
public record PlaceOrderRequest(
        @NotNull UUID requestId,
        @NotNull @Size(min = 1, max = 50, message = "주문할 상품은 1~50개여야 합니다.") List<@Valid @NotNull OrderItemRequest> items,
        @NotNull(message = "배송지를 선택해 주세요.") @Positive Long addressId,
        @NotNull @PositiveOrZero Integer expectedTotalAmount,
        boolean fromCart) {

    PlaceOrderCommand toCommand() {
        return new PlaceOrderCommand(requestId, items.stream().map(OrderItemRequest::toInput).toList(),
                addressId, expectedTotalAmount, fromCart);
    }
}
