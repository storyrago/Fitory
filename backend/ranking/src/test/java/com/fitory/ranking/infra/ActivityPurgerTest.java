package com.fitory.ranking.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.domain.WishRepository;
import com.fitory.ranking.support.IntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ActivityPurgerTest extends IntegrationTest {

    @Autowired
    ActivityPurger purger;

    private void view(long productId, LocalDate date) {
        jdbc.sql("INSERT INTO member_views (member_id, product_id, view_date) VALUES (3, ?, ?)")
                .params(productId, date).update();
    }

    @Test
    void 조회는_31일까지_남기고_더_오래된_날짜는_지운다() {
        LocalDate today = LocalDate.now(BusinessTime.ZONE);
        view(1, today.minusDays(31));
        view(2, today.minusDays(30));
        view(3, today);

        purger.purgeOnce();

        assertThat(jdbc.sql("SELECT product_id FROM member_views ORDER BY product_id").query(Long.class).list())
                .containsExactly(2L, 3L);
    }

    private void purchase(long orderLineId, Instant confirmedAt) {
        jdbc.sql("""
                INSERT INTO member_purchases (order_line_id, member_id, product_id, quantity, confirmed_at)
                VALUES (?, 3, 75, 1, ?::timestamptz)""")
                .params(orderLineId, confirmedAt.toString()).update();
    }

    @Test
    void 구매는_31일_전_0시보다_앞선_기록을_지운다() {
        Instant keepFrom = BusinessTime.startOfDay(LocalDate.now(BusinessTime.ZONE).minusDays(30));
        purchase(1, keepFrom.minus(Duration.ofSeconds(1)));
        purchase(2, keepFrom);

        purger.purgeOnce();

        assertThat(jdbc.sql("SELECT order_line_id FROM member_purchases").query(Long.class).list())
                .containsExactly(2L);
    }

    @Autowired
    WishRepository wishes;

    @Test
    void 찜은_마지막_이벤트가_31일_전_0시보다_앞선_줄을_지운다() {
        Instant keepFrom = BusinessTime.startOfDay(LocalDate.now(BusinessTime.ZONE).minusDays(30));
        wishes.apply(3, 1, true, keepFrom.minus(Duration.ofSeconds(1)));
        wishes.apply(3, 2, true, keepFrom);

        purger.purgeOnce();

        assertThat(jdbc.sql("SELECT product_id FROM member_wishes").query(Long.class).list()).containsExactly(2L);
    }
}
