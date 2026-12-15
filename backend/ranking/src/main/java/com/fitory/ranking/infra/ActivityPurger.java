package com.fitory.ranking.infra;

import com.fitory.ranking.application.RankingProperties;
import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.domain.PurchaseRepository;
import com.fitory.ranking.domain.ViewRepository;
import com.fitory.ranking.domain.WishRepository;
import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 관심 점수는 오늘 포함 window-days(30)일만 센다. 하루 여유를 두어 31일치를 남기고 그보다 오래된 기록을 지운다.
 * 찜은 마지막 이벤트 시각으로 지운다. 매일 새벽 4시 30분(서울)에 돈다.
 */
@Component
public class ActivityPurger {

    private static final Logger log = LoggerFactory.getLogger(ActivityPurger.class);

    private final ViewRepository views;
    private final PurchaseRepository purchases;
    private final WishRepository wishes;
    private final RankingProperties props;
    private final Clock clock;

    public ActivityPurger(ViewRepository views, PurchaseRepository purchases, WishRepository wishes,
                          RankingProperties props, Clock clock) {
        this.views = views;
        this.purchases = purchases;
        this.wishes = wishes;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(cron = "0 30 4 * * *", zone = "Asia/Seoul")
    void run() {
        purgeOnce();
    }

    public void purgeOnce() {
        LocalDate keepFrom = BusinessTime.today(clock).minusDays(props.windowDays());
        int deletedViews = views.deleteBefore(keepFrom);
        int deletedPurchases = purchases.deleteBefore(BusinessTime.startOfDay(keepFrom));
        int deletedWishes = wishes.deleteBefore(BusinessTime.startOfDay(keepFrom));
        log.info("{} 이전 조회 기록 {}건, 구매 기록 {}건, 찜 기록 {}건을 지웠습니다",
                keepFrom, deletedViews, deletedPurchases, deletedWishes);
    }
}
