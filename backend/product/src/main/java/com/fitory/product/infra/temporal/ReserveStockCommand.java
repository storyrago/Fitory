package com.fitory.product.infra.temporal;

import java.util.List;

public record ReserveStockCommand(long orderId, List<Line> lines) {

    public record Line(long variantId, int quantity) {
    }
}
