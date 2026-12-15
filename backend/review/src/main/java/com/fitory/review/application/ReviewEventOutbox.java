package com.fitory.review.application;

import com.fitory.review.domain.OutboxEvent;
import com.fitory.review.domain.OutboxEventRepository;
import com.fitory.review.domain.ProductReviewStats;
import com.fitory.review.domain.Review;
import com.fitory.review.domain.ReviewEventType;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * 후기 이벤트를 아웃박스에 쓴다. 후기를 저장하는 트랜잭션 안에서만 부를 수 있다.
 * 저장이 되돌려지면 이벤트도 함께 사라지고, 커밋되면 이벤트도 반드시 남는다.
 */
@Component
public class ReviewEventOutbox {

    private final OutboxEventRepository events;
    private final JsonMapper json;
    private final Clock clock;

    public ReviewEventOutbox(OutboxEventRepository events, JsonMapper json, Clock clock) {
        this.events = events;
        this.json = json;
        this.clock = clock;
    }

    /** 후기의 지금 핏과 수정 시각으로 기록한다. 핏이 null이면 부르지 않는다(FitMarkPolicy). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void fitMarked(Review review) {
        UUID eventId = UUID.randomUUID();
        ReviewEventType type = ReviewEventType.REVIEW_FIT_MARKED;
        ReviewFitMarkedPayload payload = new ReviewFitMarkedPayload(eventId, type.name(), review.getOrderLineId(),
                review.getMemberId(), review.getFit(), review.getUpdatedAt());
        events.save(OutboxEvent.create(eventId, review.getOrderLineId(), type, json.writeValueAsString(payload),
                clock.instant()));
    }

    /** 합계를 고친 트랜잭션 안에서 부른다. 키는 상품 번호다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void statsChanged(ProductReviewStats stats) {
        UUID eventId = UUID.randomUUID();
        ReviewEventType type = ReviewEventType.REVIEW_STATS_CHANGED;
        ReviewStatsChangedPayload payload = new ReviewStatsChangedPayload(eventId, type.name(), clock.instant(),
                stats.productId(), stats.reviewCount(), stats.ratingSum(), stats.version());
        events.save(OutboxEvent.create(eventId, stats.productId(), type, json.writeValueAsString(payload),
                clock.instant()));
    }
}
