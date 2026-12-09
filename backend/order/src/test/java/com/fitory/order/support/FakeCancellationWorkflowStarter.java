package com.fitory.order.support;

import com.fitory.order.application.CancellationWorkflowStarter;
import com.fitory.order.domain.OrderCancellation;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Temporal 대신 시작을 요청받은 취소 번호를 기록한다. failNext(true)면 다음 한 번은 실패한다.
 * delegateTo로 실제 구현을 넘기면 기록하면서 실제로도 시작한다.
 */
public class FakeCancellationWorkflowStarter implements CancellationWorkflowStarter {

    private final List<Long> started = new CopyOnWriteArrayList<>();
    private volatile boolean failNext;
    private volatile CancellationWorkflowStarter delegate;

    public void failNext(boolean failNext) {
        this.failNext = failNext;
    }

    /** 이후 시작 요청을 실제 구현에도 넘긴다. reset()하면 풀린다. */
    public void delegateTo(CancellationWorkflowStarter delegate) {
        this.delegate = delegate;
    }

    /** 시작에 성공한 취소 번호. 받은 순서대로. */
    public List<Long> started() {
        return List.copyOf(started);
    }

    public void reset() {
        started.clear();
        failNext = false;
        delegate = null;
    }

    @Override
    public void start(OrderCancellation cancellation) {
        if (failNext) {
            failNext = false;
            throw new IllegalStateException("워크플로 시작 실패(테스트)");
        }
        CancellationWorkflowStarter target = delegate;
        if (target != null) {
            target.start(cancellation);
        }
        started.add(cancellation.getId());
    }
}
