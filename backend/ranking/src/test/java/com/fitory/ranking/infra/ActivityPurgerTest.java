package com.fitory.ranking.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.support.IntegrationTest;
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
}
