package com.fitory.order.infra.temporal;

import io.grpc.Context;
import io.temporal.client.WorkflowExecutionAlreadyStarted;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 워크플로 시작 요청을 시간 제한 안에서 보낸다. Temporal에 닿지 않으면 SDK가 1분 가까이 재시도하므로 끊는다.
 * 같은 번호의 워크플로가 이미 있으면(끝난 것 포함) Temporal이 거절한다. 이미 시작된 것이므로 성공으로 본다.
 */
final class WorkflowStarts {

    /** 시간 제한을 재는 타이머. gRPC Context의 deadline이 이 스레드로 만료를 알린다. */
    private static final ScheduledExecutorService DEADLINE_TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "workflow-start-deadline");
        t.setDaemon(true);
        return t;
    });

    private WorkflowStarts() {}

    static void startWithin(Duration timeout, Runnable start) {
        Context.CancellableContext deadline = Context.current()
                .withDeadlineAfter(timeout.toMillis(), TimeUnit.MILLISECONDS, DEADLINE_TIMER);
        try {
            deadline.run(start);
        } catch (WorkflowExecutionAlreadyStarted e) {
            // 이미 시작됨
        } finally {
            deadline.cancel(null);
        }
    }
}
