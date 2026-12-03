package com.fitory.product.infra.temporal;

import java.util.List;

public record RestoreStockForCancellationCommand(long cancellationId, long orderId, List<Line> lines) {

    public record Line(long variantId, int quantity) {
    }
}
