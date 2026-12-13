package com.fitory.ranking.application.event;

import com.fitory.ranking.domain.ProcessedEventRepository;
import com.fitory.ranking.domain.Purchase;
import com.fitory.ranking.domain.PurchaseRepository;
import com.fitory.ranking.infra.client.ProductClient;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 주문 이벤트 하나를 트랜잭션 하나로 처리한다. 처리 기록(processed_events)도 같은 트랜잭션이라,
 * 실패하면 기록도 남지 않고 다음 재시도에서 처음부터 다시 한다(설계서 7.8).
 */
@Service
public class OrderEventHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderEventHandler.class);

    private final ProcessedEventRepository processed;
    private final PurchaseRepository purchases;
    private final ProductClient products;
    private final Clock clock;

    public OrderEventHandler(ProcessedEventRepository processed, PurchaseRepository purchases, ProductClient products,
                             Clock clock) {
        this.processed = processed;
        this.purchases = purchases;
        this.products = products;
        this.clock = clock;
    }

    /** 아직 없는 줄만 product에서 상품 번호를 한 번에 받아 넣는다. */
    @Transactional
    public boolean handle(OrderConfirmedEvent event) {
        if (!firstTime(event.eventId())) {
            return false;
        }
        List<OrderConfirmedEvent.Line> fresh = event.lines().stream()
                .filter(line -> !purchases.exists(line.orderLineId()))
                .toList();
        if (fresh.isEmpty()) {
            return true;
        }
        Map<Long, Long> productIds = products.productIdsOf(
                fresh.stream().map(OrderConfirmedEvent.Line::variantId).toList());
        for (OrderConfirmedEvent.Line line : fresh) {
            purchases.insertIfAbsent(new Purchase(line.orderLineId(), event.memberId(),
                    productIds.get(line.variantId()), line.quantity(), event.confirmedAt()));
        }
        return true;
    }

    /** 줄마다 취소 수량을 더한다. 구매 기록이 없으면 확정 이벤트를 기다리며 다시 한다. */
    @Transactional
    public boolean handle(OrderCancellationCompletedEvent event) {
        if (!firstTime(event.eventId())) {
            return false;
        }
        for (OrderCancellationCompletedEvent.Line line : event.lines()) {
            if (!purchases.addCancelled(line.orderLineId(), line.cancelledQuantity())) {
                throw new PurchaseNotFoundException(line.orderLineId());
            }
        }
        return true;
    }

    private boolean firstTime(UUID eventId) {
        if (!processed.insertIfAbsent(eventId, clock.instant())) {
            log.info("이미 처리한 주문 이벤트라 넘어갑니다: {}", eventId);
            return false;
        }
        return true;
    }
}
