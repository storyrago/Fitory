package com.fitory.ranking.api;

import static com.fitory.ranking.support.RankingTestData.stat;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.support.IntegrationTest;
import com.fitory.ranking.support.TestClient;
import com.fitory.ranking.support.TestClient.Res;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ViewApiTest extends IntegrationTest {

    private long views(long memberId) {
        return jdbc.sql("SELECT count(*) FROM member_views WHERE member_id = ?").param(memberId)
                .query(Long.class).single();
    }

    @Test
    void 상품_상세_조회를_오늘_날짜로_하루에_한_번만_기록한다() {
        stat(jdbc, 75, "HOODIE", 1);
        TestClient member = clientFor(3);

        assertThat(member.post("/api/rankings/views", Map.of("productId", 75)).status()).isEqualTo(204);
        assertThat(member.post("/api/rankings/views", Map.of("productId", 75)).status()).isEqualTo(204);

        assertThat(views(3)).isEqualTo(1);
        LocalDate date = jdbc.sql("SELECT view_date FROM member_views WHERE member_id = 3")
                .query(LocalDate.class).single();
        assertThat(date).isEqualTo(LocalDate.now(BusinessTime.ZONE));
    }

    @Test
    void 통계에_없는_상품은_204로_무시한다() {
        Res r = clientFor(3).post("/api/rankings/views", Map.of("productId", 999));

        assertThat(r.status()).isEqualTo(204);
        assertThat(views(3)).isZero();
    }

    @Test
    void 상품_번호가_없으면_400이다() {
        Res r = clientFor(3).post("/api/rankings/views", Map.of());

        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("INVALID_INPUT");
    }
}
