package com.fitory.size.application.event;

import com.fitory.size.domain.ReferenceGarmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 후기 핏 이벤트를 기준 옷에 반영한다. 시각을 비교해 바꾸므로 같은 이벤트를 두 번 받아도 결과가 같다.
 * 그래서 processed_events를 쓰지 않는다.
 */
@Service
public class ReviewEventHandler {

    private static final Logger log = LoggerFactory.getLogger(ReviewEventHandler.class);

    private final ReferenceGarmentRepository garments;

    public ReviewEventHandler(ReferenceGarmentRepository garments) {
        this.garments = garments;
    }

    @Transactional
    public boolean handle(ReviewFitMarkedEvent event) {
        if (garments.markFitFeedbackIfNewer(event.orderLineId(), event.memberId(), event.fit(), event.markedAt()) == 1) {
            return true;
        }
        var garment = garments.findByOrderLineId(event.orderLineId())
                .orElseThrow(() -> new FitTargetMissingException(event.orderLineId()));
        if (garment.getMemberId() != event.memberId()) {
            log.warn("후기 핏 이벤트의 회원 {}과 기준 옷의 회원 {}이 달라 넘어갑니다. 주문 줄 {}",
                    event.memberId(), garment.getMemberId(), event.orderLineId());
        } else {
            log.info("더 늦은 핏 표시가 있어 후기 핏 이벤트를 넘어갑니다. 주문 줄 {}", event.orderLineId());
        }
        return false;
    }
}
