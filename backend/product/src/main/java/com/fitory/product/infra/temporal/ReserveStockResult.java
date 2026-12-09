package com.fitory.product.infra.temporal;

import java.util.List;

/** 재고 부족은 예외가 아니라 결과다. 다시 시도해도 같으므로 Temporal이 재시도하지 않게 값으로 돌려준다. */
public record ReserveStockResult(boolean reserved, List<Long> shortVariantIds) {
}
