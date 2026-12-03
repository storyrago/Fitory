package com.fitory.order.saga;

import java.util.List;

public record RestoreStockForCancellationCommand(long cancellationId, long orderId, List<Line> lines) {

    public record Line(long variantId, int quantity) {
    }
}
