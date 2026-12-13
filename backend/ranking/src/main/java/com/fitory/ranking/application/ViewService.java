package com.fitory.ranking.application;

import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.domain.ProductStatRepository;
import com.fitory.ranking.domain.ViewRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;

/** 상품 상세 조회 기록(설계서 7.7). 같은 날 두 번째부터와 통계에 없는 상품은 조용히 무시한다. */
@Service
public class ViewService {

    private final ProductStatRepository stats;
    private final ViewRepository views;
    private final Clock clock;

    public ViewService(ProductStatRepository stats, ViewRepository views, Clock clock) {
        this.stats = stats;
        this.views = views;
        this.clock = clock;
    }

    public void record(long memberId, long productId) {
        if (!stats.exists(productId)) {
            return;
        }
        views.record(memberId, productId, BusinessTime.today(clock));
    }
}
