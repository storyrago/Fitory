package com.fitory.product.infra;

import com.fitory.product.application.RatingBaselineService;
import com.fitory.product.domain.RatingBaseline;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 서버가 뜨면 바로 한 번, 그 뒤 refresh-interval마다 기준값을 다시 계산한다. 실패하면 이전 값을 그대로 쓴다. */
@Component
public class RatingBaselineScheduler {

    private static final Logger log = LoggerFactory.getLogger(RatingBaselineScheduler.class);

    private final RatingBaselineService baselines;

    public RatingBaselineScheduler(RatingBaselineService baselines) {
        this.baselines = baselines;
    }

    @Scheduled(fixedDelayString = "${fitory.rating-baseline.refresh-interval}", initialDelay = 0)
    void run() {
        try {
            RatingBaseline b = baselines.refresh();
            log.debug("보정 평점 기준값 C={}, m={}", b.averageRating(), b.priorCount());
        } catch (RuntimeException e) {
            log.warn("보정 평점 기준값을 다시 계산하지 못했습니다. 이전 값을 씁니다: {}", e.getMessage());
        }
    }
}
