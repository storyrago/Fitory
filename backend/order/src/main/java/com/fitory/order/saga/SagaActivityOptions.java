package com.fitory.order.saga;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import java.time.Duration;

/** 주문 사가와 취소 워크플로가 같이 쓰는 액티비티 재시도 정책. */
final class SagaActivityOptions {

    static final String PRODUCT_QUEUE = "product";
    static final String PAYMENT_QUEUE = "payment";

    private static final Duration UNDO_ATTEMPT_TIMEOUT = Duration.ofSeconds(10);

    private SagaActivityOptions() {}

    /** 정해진 시간 안에서만 시도한다. 일시 오류는 그 안에서 다시 시도하고, 시간이 지나면 실패로 본다. */
    static ActivityOptions tryWithin(String queue, long timeoutMillis) {
        return ActivityOptions.newBuilder()
                .setTaskQueue(queue)
                .setScheduleToCloseTimeout(Duration.ofMillis(timeoutMillis))
                .setRetryOptions(RetryOptions.newBuilder()
                        .setInitialInterval(Duration.ofSeconds(1))
                        .setBackoffCoefficient(2)
                        .build())
                .build();
    }

    /** 포기하지 않는다. 서비스가 꺼져 있으면 대기열에서 기다렸다가 살아나면 처리된다. nonRetryable 실패만 멈춘다. */
    static ActivityOptions untilDone(String queue, long maxRetryIntervalMillis) {
        return ActivityOptions.newBuilder()
                .setTaskQueue(queue)
                .setStartToCloseTimeout(UNDO_ATTEMPT_TIMEOUT)
                .setRetryOptions(RetryOptions.newBuilder()
                        .setInitialInterval(Duration.ofSeconds(1))
                        .setBackoffCoefficient(2)
                        .setMaximumInterval(Duration.ofMillis(maxRetryIntervalMillis))
                        .setMaximumAttempts(0)
                        .build())
                .build();
    }
}
