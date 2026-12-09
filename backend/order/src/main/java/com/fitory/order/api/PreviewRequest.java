package com.fitory.order.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record PreviewRequest(
        @NotNull @Size(min = 1, max = 50, message = "주문할 상품은 1~50개여야 합니다.") List<@Valid @NotNull OrderItemRequest> items) {
}
