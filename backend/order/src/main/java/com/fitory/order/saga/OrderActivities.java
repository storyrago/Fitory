package com.fitory.order.saga;

import com.fitory.order.domain.FailureReason;
import io.temporal.activity.ActivityInterface;

/** 주문 상태를 바꾸는 order 자신의 액티비티(작업 대기열 order). 워크플로 코드는 DB를 직접 만지지 않는다. */
@ActivityInterface
public interface OrderActivities {

    void markConfirmed(long orderId);

    void markFailed(long orderId, FailureReason reason);

    void markCancellationCompleted(long cancellationId);
}
