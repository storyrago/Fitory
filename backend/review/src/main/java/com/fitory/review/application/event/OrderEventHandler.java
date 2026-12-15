package com.fitory.review.application.event;

import com.fitory.review.application.ReviewStatsWriter;
import com.fitory.review.application.product.VariantInfo;
import com.fitory.review.domain.ProcessedEventRepository;
import com.fitory.review.domain.ReviewEligibility;
import com.fitory.review.domain.ReviewEligibilityRepository;
import com.fitory.review.domain.ReviewRepository;
import com.fitory.review.infra.client.ProductClient;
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
    private final ReviewEligibilityRepository eligibilities;
    private final ReviewRepository reviews;
    private final ProductClient products;
    private final Clock clock;
    private final ReviewStatsWriter stats;

    public OrderEventHandler(ProcessedEventRepository processed, ReviewEligibilityRepository eligibilities,
                             ReviewRepository reviews, ProductClient products, Clock clock,
                             ReviewStatsWriter stats) {
        this.processed = processed;
        this.eligibilities = eligibilities;
        this.reviews = reviews;
        this.products = products;
        this.clock = clock;
        this.stats = stats;
    }

    /** 줄마다 상품 정보를 product에서 받아 작성 자격을 만든다. 이미 있는 줄은 넘어간다. */
    @Transactional
    public boolean handle(OrderConfirmedEvent event) {
        if (!firstTime(event.eventId())) {
            return false;
        }
        for (OrderConfirmedEvent.Line line : event.lines()) {
            if (eligibilities.existsById(line.orderLineId())) {
                continue;
            }
            VariantInfo info = products.variant(line.variantId());
            eligibilities.save(new ReviewEligibility(line.orderLineId(), event.memberId(), event.orderId(),
                    info.productId(), line.variantId(), info.brandName(), info.productName(), info.sizeLabel(),
                    line.quantity(), event.confirmedAt()));
        }
        return true;
    }

    /** 취소된 수량을 더한다. 남은 수량이 0이 되면 그 줄의 후기를 숨긴다. 자격 행을 잠가 후기 쓰기와 겹치지 않게 한다. */
    @Transactional
    public boolean handle(OrderCancellationCompletedEvent event) {
        if (!firstTime(event.eventId())) {
            return false;
        }
        for (OrderCancellationCompletedEvent.Line line : event.lines()) {
            ReviewEligibility eligibility = eligibilities.findForUpdate(line.orderLineId())
                    .orElseThrow(() -> new EligibilityNotFoundException(line.orderLineId()));
            eligibility.cancel(line.cancelledQuantity());
            if (eligibility.remainingQuantity() == 0) {
                hide(line.orderLineId());
            }
        }
        return true;
    }

    /**
     * 후기 행을 잠그고 숨긴다. 이미 숨겼거나 지운 후기는 합계에서 다시 빼지 않는다.
     * hideByOrderLineId는 영속성 컨텍스트를 비우므로 값을 먼저 꺼내 둔다.
     */
    private void hide(long orderLineId) {
        reviews.findByOrderLineIdForUpdate(orderLineId)
                .filter(review -> !review.isHidden())
                .ifPresent(review -> {
                    long productId = review.getProductId();
                    int rating = review.getRating();
                    reviews.hideByOrderLineId(orderLineId);
                    stats.apply(productId, -1, -rating);
                });
    }

    private boolean firstTime(UUID eventId) {
        if (processed.insertIfAbsent(eventId, clock.instant()) == 0) {
            log.info("이미 처리한 주문 이벤트라 넘어갑니다: {}", eventId);
            return false;
        }
        return true;
    }
}
