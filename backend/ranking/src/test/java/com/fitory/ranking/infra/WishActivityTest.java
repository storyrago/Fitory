package com.fitory.ranking.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.domain.ActivityRepository;
import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.domain.WishRepository;
import com.fitory.ranking.domain.picks.SubTypeActivity;
import com.fitory.ranking.support.IntegrationTest;
import com.fitory.ranking.support.RankingTestData;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class WishActivityTest extends IntegrationTest {

    @Autowired
    WishRepository wishes;

    @Autowired
    ActivityRepository activities;

    private static final Instant T = Instant.parse("2026-12-15T01:00:00Z");

    private Boolean wished(long productId) {
        return jdbc.sql("SELECT wished FROM member_wishes WHERE member_id = 3 AND product_id = ?")
                .param(productId).query(Boolean.class).optional().orElse(null);
    }

    @Test
    void 늦은_이벤트만_반영해_순서가_바뀌어_와도_마지막_상태가_남는다() {
        assertThat(wishes.apply(3, 75, true, T)).isTrue();
        assertThat(wishes.apply(3, 75, false, T.plusSeconds(10))).isTrue();
        // 다시 보내기로 앞선 찜 이벤트가 늦게 왔다
        assertThat(wishes.apply(3, 75, true, T)).isFalse();
        assertThat(wishes.apply(3, 75, true, T.plusSeconds(10))).isFalse();
        assertThat(wished(75)).isFalse();

        assertThat(wishes.apply(3, 75, true, T.plusSeconds(20))).isTrue();
        assertThat(wished(75)).isTrue();
    }

    @Test
    void 풀기가_먼저_와도_줄을_남겨_뒤의_찜이_앞서지_못한다() {
        assertThat(wishes.apply(3, 76, false, T.plusSeconds(10))).isTrue();
        assertThat(wishes.apply(3, 76, true, T)).isFalse();
        assertThat(wished(76)).isFalse();
    }

    @Test
    void 관심_점수는_지금_찜해_두었고_찜한_지_30일_안인_것만_센다() {
        LocalDate today = LocalDate.now(BusinessTime.ZONE);
        LocalDate since = today.minusDays(29);
        RankingTestData.stat(jdbc, 75, "COAT", 0);
        RankingTestData.stat(jdbc, 76, "COAT", 0);
        RankingTestData.stat(jdbc, 77, "HOODIE", 0);
        RankingTestData.stat(jdbc, 78, "DENIM", 0);
        Instant now = Instant.now();
        wishes.apply(3, 75, true, now);
        wishes.apply(3, 76, true, now);
        // 풀었다
        wishes.apply(3, 77, true, now.minusSeconds(60));
        wishes.apply(3, 77, false, now);
        // 30일보다 오래전에 찜했다
        wishes.apply(3, 78, true, BusinessTime.startOfDay(since).minus(Duration.ofSeconds(1)));

        assertThat(activities.activity(3, since)).containsExactly(new SubTypeActivity("COAT", 0, 0, 2, null));
    }
}
