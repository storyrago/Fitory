package com.fitory.product.infra.temporal;

import com.fitory.product.application.ReserveLine;
import com.fitory.product.application.ReserveOutcome;
import com.fitory.product.application.StockReservationService;
import com.fitory.product.application.StockRestoreRejectedException;
import io.temporal.activity.Activity;
import io.temporal.failure.ApplicationFailure;
import io.temporal.spring.boot.ActivityImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@ActivityImpl(taskQueues = "product")
public class StockActivitiesImpl implements StockActivities {

    private static final Logger log = LoggerFactory.getLogger(StockActivitiesImpl.class);
    private static final int ALERT_ATTEMPT = 5;

    private final StockReservationService service;

    public StockActivitiesImpl(StockReservationService service) {
        this.service = service;
    }

    @Override
    public ReserveStockResult reserveStock(ReserveStockCommand command) {
        ReserveOutcome outcome = service.reserve(command.orderId(), command.lines().stream()
                .map(l -> new ReserveLine(l.variantId(), l.quantity()))
                .toList());
        return new ReserveStockResult(outcome.reserved(), outcome.shortVariantIds());
    }

    /** 되돌리기는 끝날 때까지 재시도된다. 오래 실패하면 사람이 볼 수 있게 ERROR로 남긴다. */
    @Override
    public void restoreStock(long orderId) {
        int attempt = Activity.getExecutionContext().getInfo().getAttempt();
        if (attempt >= ALERT_ATTEMPT) {
            log.error("재고 복구를 {}번째 시도합니다. 주문 {}", attempt, orderId);
        }
        service.restore(orderId);
    }

    /** 취소 워크플로가 부른다. 끝날 때까지 재시도되지만, 기록과 맞지 않는 요청은 재시도해도 같으므로 바로 실패시킨다. */
    @Override
    public void restoreStockForCancellation(RestoreStockForCancellationCommand command) {
        int attempt = Activity.getExecutionContext().getInfo().getAttempt();
        if (attempt >= ALERT_ATTEMPT) {
            log.error("취소 재고 복구를 {}번째 시도합니다. 취소 {}", attempt, command.cancellationId());
        }
        try {
            service.restoreForCancellation(command.cancellationId(), command.orderId(), command.lines().stream()
                    .map(l -> new ReserveLine(l.variantId(), l.quantity()))
                    .toList());
        } catch (StockRestoreRejectedException e) {
            log.error("취소 재고 복구를 거부했습니다. 취소 {}: {}", command.cancellationId(), e.getMessage());
            throw ApplicationFailure.newNonRetryableFailure(e.getMessage(), "StockRestoreRejected");
        }
    }
}
