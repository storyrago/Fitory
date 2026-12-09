package com.fitory.order.saga;

import java.util.List;

public record ReserveStockResult(boolean reserved, List<Long> shortVariantIds) {
}
