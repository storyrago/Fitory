package com.fitory.order.saga;

import io.temporal.activity.ActivityInterface;

/** product의 재고 액티비티(작업 대기열 product). product의 같은 이름 인터페이스와 메서드 이름, 필드 이름이 같아야 한다. */
@ActivityInterface
public interface StockActivities {

    ReserveStockResult reserveStock(ReserveStockCommand command);

    void restoreStock(long orderId);

    void restoreStockForCancellation(RestoreStockForCancellationCommand command);
}
