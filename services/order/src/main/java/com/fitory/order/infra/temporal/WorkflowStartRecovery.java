package com.fitory.order.infra.temporal;

import com.fitory.order.application.CancellationService;
import com.fitory.order.application.OrderService;
import com.fitory.order.infra.SagaProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * DB 저장과 워크플로 시작은 서로 다른 시스템이라 한 트랜잭션으로 묶을 수 없다.
 * 저장 직후 order가 죽거나 Temporal이 꺼져 있으면 시작되지 않은 주문이나 승인된 취소가 남는다. 주기적으로 찾아 시작한다.
 */
@Component
public class WorkflowStartRecovery {

    private static final Logger log = LoggerFactory.getLogger(WorkflowStartRecovery.class);

    private final OrderService orderService;
    private final CancellationService cancellationService;
    private final SagaProperties saga;

    public WorkflowStartRecovery(OrderService orderService, CancellationService cancellationService,
                                 SagaProperties saga) {
        this.orderService = orderService;
        this.cancellationService = cancellationService;
        this.saga = saga;
    }

    @Scheduled(fixedDelayString = "${fitory.saga.recovery-delay}", initialDelayString = "${fitory.saga.recovery-delay}")
    void run() {
        int orders = orderService.retryWorkflowStarts(saga.recoveryDelay());
        if (orders > 0) {
            log.info("워크플로를 시작하지 못했던 주문 {}건을 시작했습니다", orders);
        }
        int cancellations = cancellationService.retryWorkflowStarts(saga.recoveryDelay());
        if (cancellations > 0) {
            log.info("워크플로를 시작하지 못했던 취소 {}건을 시작했습니다", cancellations);
        }
    }
}
