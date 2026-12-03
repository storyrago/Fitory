package com.fitory.product.infra.temporal;

import io.temporal.activity.ActivityInterface;

/**
 * order의 주문 워크플로가 부르는 재고 액티비티. 작업 대기열은 product.
 * order는 이 인터페이스를 자기 쪽에 따로 둔다. 메서드 이름(= 액티비티 이름)과 입출력 필드 이름이 약속이다.
 */
@ActivityInterface
public interface StockActivities {

    ReserveStockResult reserveStock(ReserveStockCommand command);

    void restoreStock(long orderId);

    void restoreStockForCancellation(RestoreStockForCancellationCommand command);
}
