package com.fitory.order.saga;

import java.util.List;

public record PlaceOrderInput(long orderId, int totalAmount, List<ReserveStockCommand.Line> lines,
                              SagaTimeouts timeouts) {
}
