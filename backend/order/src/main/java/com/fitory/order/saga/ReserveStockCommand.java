package com.fitory.order.saga;

import java.util.List;

public record ReserveStockCommand(long orderId, List<Line> lines) {

    public record Line(long variantId, int quantity) {
    }
}
