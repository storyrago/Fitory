package com.fitory.product.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.application.event.ReviewStatsChangedEvent;
import com.fitory.product.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ReviewStatsCopyServiceTest extends IntegrationTest {

    @Autowired
    ReviewStatsCopyService copies;

    private static ReviewStatsChangedEvent event(int count, long sum, long version) {
        return new ReviewStatsChangedEvent(UUID.randomUUID(), 75, count, sum, version);
    }

    private String row() {
        return jdbc.sql("SELECT review_count || '/' || rating_sum || '/' || version FROM product_review_stats WHERE product_id = 75")
                .query(String.class).single();
    }

    @Test
    void 버전이_클_때만_덮어쓰고_같거나_작으면_무시한다() {
        assertThat(copies.apply(event(3, 12, 2))).isTrue();
        assertThat(row()).isEqualTo("3/12/2");

        assertThat(copies.apply(event(2, 8, 1))).isFalse();
        assertThat(copies.apply(event(9, 9, 2))).isFalse();
        assertThat(row()).isEqualTo("3/12/2");

        assertThat(copies.apply(event(4, 17, 3))).isTrue();
        assertThat(row()).isEqualTo("4/17/3");
    }
}
