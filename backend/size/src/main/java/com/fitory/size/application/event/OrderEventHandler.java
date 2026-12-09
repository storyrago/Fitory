package com.fitory.size.application.event;

import com.fitory.size.application.product.VariantSizeInfo;
import com.fitory.size.domain.ProcessedEventRepository;
import com.fitory.size.domain.ReferenceGarment;
import com.fitory.size.domain.ReferenceGarmentRepository;
import com.fitory.size.infra.client.ProductSizeClient;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 주문 이벤트 하나를 트랜잭션 하나로 처리한다. 처리 기록(processed_events)도 같은 트랜잭션이라,
 * 실패하면 기록도 남지 않고 다음 재시도에서 처음부터 다시 한다.
 */
@Service
public class OrderEventHandler {

    private static final Logger log = LoggerFactory.getLogger(OrderEventHandler.class);

    private final ProcessedEventRepository processed;
    private final ReferenceGarmentRepository garments;
    private final ProductSizeClient products;
    private final Clock clock;

    public OrderEventHandler(ProcessedEventRepository processed, ReferenceGarmentRepository garments,
                             ProductSizeClient products, Clock clock) {
        this.processed = processed;
        this.garments = garments;
        this.products = products;
        this.clock = clock;
    }

    /** 구매한 옷마다 기준 옷을 만든다. product 호출이 실패하면 예외가 나가고 재시도된다. */
    @Transactional
    public boolean handle(OrderConfirmedEvent event) {
        if (!firstTime(event.eventId())) {
            return false;
        }
        for (OrderConfirmedEvent.Line line : event.lines()) {
            if (garments.existsByOrderLineId(line.orderLineId())) {
                continue;
            }
            VariantSizeInfo info = products.variant(line.variantId());
            garments.save(new ReferenceGarment(event.memberId(), event.orderId(), line.orderLineId(),
                    info.productId(), line.variantId(), info.brandName(), info.productName(), info.sizeLabel(),
                    info.category(), info.subType(), info.fit(), info.shoulderType(), info.silhouette(),
                    line.quantity(), event.confirmedAt(), info.measurements()));
        }
        return true;
    }

    /** 취소된 수량만큼 기준 옷의 남은 수량을 줄인다. 0이 되면 추천에 쓰지 않는다. */
    @Transactional
    public boolean handle(OrderCancellationCompletedEvent event) {
        if (!firstTime(event.eventId())) {
            return false;
        }
        for (OrderCancellationCompletedEvent.Line line : event.lines()) {
            ReferenceGarment garment = garments.findByOrderLineId(line.orderLineId())
                    .orElseThrow(() -> new GarmentNotFoundException(line.orderLineId()));
            garment.cancel(line.cancelledQuantity());
        }
        return true;
    }

    private boolean firstTime(UUID eventId) {
        if (processed.insertIfAbsent(eventId, clock.instant()) == 0) {
            log.info("이미 처리한 주문 이벤트라 넘어갑니다: {}", eventId);
            return false;
        }
        return true;
    }
}
