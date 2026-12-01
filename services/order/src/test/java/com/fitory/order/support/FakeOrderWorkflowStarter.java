package com.fitory.order.support;

import com.fitory.order.application.OrderWorkflowStarter;
import com.fitory.order.domain.Order;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Temporal 대신 시작을 요청받은 주문 번호를 기록한다. failNext(true)면 다음 한 번은 실패한다. */
public class FakeOrderWorkflowStarter implements OrderWorkflowStarter {

    private final List<Long> started = new CopyOnWriteArrayList<>();
    private volatile boolean failNext;

    public void failNext(boolean failNext) {
        this.failNext = failNext;
    }

    /** 시작에 성공한 주문 번호. 받은 순서대로. */
    public List<Long> started() {
        return List.copyOf(started);
    }

    public void reset() {
        started.clear();
        failNext = false;
    }

    @Override
    public void start(Order order) {
        if (failNext) {
            failNext = false;
            throw new IllegalStateException("워크플로 시작 실패(테스트)");
        }
        started.add(order.getId());
    }
}
