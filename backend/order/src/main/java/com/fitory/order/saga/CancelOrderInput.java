package com.fitory.order.saga;

import java.util.List;

/** 재시도 최대 간격은 설정값을 입력으로 받는다(SagaTimeouts와 같은 이유). */
public record CancelOrderInput(long cancellationId, long orderId, int refundAmount,
                               List<RestoreStockForCancellationCommand.Line> lines, long maxRetryIntervalMillis) {
}
