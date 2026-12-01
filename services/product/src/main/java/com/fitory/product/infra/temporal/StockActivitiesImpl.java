package com.fitory.product.infra.temporal;

import com.fitory.product.application.ReserveLine;
import com.fitory.product.application.ReserveOutcome;
import com.fitory.product.application.StockReservationService;
import io.temporal.activity.Activity;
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
}
