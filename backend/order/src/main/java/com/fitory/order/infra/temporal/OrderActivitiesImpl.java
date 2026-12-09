package com.fitory.order.infra.temporal;

import com.fitory.order.application.CancellationService;
import com.fitory.order.application.OrderService;
import com.fitory.order.domain.FailureReason;
import com.fitory.order.saga.OrderActivities;
import com.fitory.order.saga.PlaceOrderWorkflowImpl;
import io.temporal.activity.Activity;
import io.temporal.spring.boot.ActivityImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@ActivityImpl(taskQueues = PlaceOrderWorkflowImpl.TASK_QUEUE)
public class OrderActivitiesImpl implements OrderActivities {

    private static final Logger log = LoggerFactory.getLogger(OrderActivitiesImpl.class);
    private static final int ALERT_ATTEMPT = 5;

    private final OrderService orderService;
    private final CancellationService cancellationService;

    public OrderActivitiesImpl(OrderService orderService, CancellationService cancellationService) {
        this.orderService = orderService;
        this.cancellationService = cancellationService;
    }

    @Override
    public void markConfirmed(long orderId) {
        alertIfRetriedOften("주문 확정", "주문", orderId);
        orderService.markConfirmed(orderId);
    }

    @Override
    public void markFailed(long orderId, FailureReason reason) {
        alertIfRetriedOften("주문 실패 처리", "주문", orderId);
        orderService.markFailed(orderId, reason);
    }

    @Override
    public void markCancellationCompleted(long cancellationId) {
        alertIfRetriedOften("취소 완료 처리", "취소", cancellationId);
        cancellationService.markCompleted(cancellationId);
    }

    private static void alertIfRetriedOften(String what, String target, long id) {
        int attempt = Activity.getExecutionContext().getInfo().getAttempt();
        if (attempt >= ALERT_ATTEMPT) {
            log.error("{}를 {}번째 시도합니다. {} {}", what, attempt, target, id);
        }
    }
}
