package com.fitory.ranking.api;

import static com.fitory.ranking.support.RankingTestData.baseline;
import static com.fitory.ranking.support.RankingTestData.stat;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.support.IntegrationTest;
import com.fitory.ranking.support.Stats;
import com.fitory.ranking.support.TestClient.Res;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class PicksApiTest extends IntegrationTest {

    private final LocalDate today = LocalDate.now(BusinessTime.ZONE);

    @BeforeEach
    void setUp() {
        baseline(jdbc, "4.00", 1);
        // 후드 판매량 합 160, 절반 80 → 1번(100)이 흔한 상품
        stat(jdbc, 1, "HOODIE", 100, 30, 150, Stats.OLD);
        stat(jdbc, 2, "HOODIE", 30, 10, 48, Stats.OLD);   // 보정 평점 4.73
        stat(jdbc, 3, "HOODIE", 20, 1, 5, Stats.OLD);     // 4.5
        stat(jdbc, 4, "HOODIE", 0, 0, 0, today);          // 신상품
        stat(jdbc, 5, "HOODIE", 10);                      // 4.0
        stat(jdbc, 11, "COAT", 50);
        stat(jdbc, 12, "COAT", 5);
        stat(jdbc, 21, "DENIM", 40);
        stat(jdbc, 22, "DENIM", 1);
    }

    private void view(long memberId, long productId) {
        jdbc.sql("INSERT INTO member_views (member_id, product_id, view_date) VALUES (?, ?, ?)")
                .params(memberId, productId, today).update();
    }

    private void purchase(long memberId, long orderLineId, long productId, int cancelled) {
        jdbc.sql("""
                INSERT INTO member_purchases (order_line_id, member_id, product_id, quantity, cancelled_quantity, confirmed_at)
                VALUES (?, ?, ?, 1, ?, now())""")
                .params(orderLineId, memberId, productId, cancelled).update();
    }

    private static List<Long> ids(JsonNode section) {
        List<Long> ids = new ArrayList<>();
        section.get("items").forEach(i -> ids.add(i.get("product").get("id").asLong()));
        return ids;
    }

    @Test
    void 비로그인은_카테고리마다_가장_많이_팔린_세부_유형_구역이다() {
        Res r = newClient().get("/api/rankings/picks");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("personalized").asBoolean()).isFalse();
        JsonNode sections = r.body().get("sections");
        assertThat(sections).hasSize(3);
        JsonNode hoodie = sections.get(0);
        assertThat(hoodie.get("subType").asString()).isEqualTo("HOODIE");
        assertThat(hoodie.get("subTypeName").asString()).isEqualTo("후드");
        assertThat(hoodie.get("category").asString()).isEqualTo("TOP");
        assertThat(hoodie.get("reason").asString()).isEqualTo("POPULAR_CATEGORY");
        // 신상품 4번이 앞, 그다음 보정 평점 순. 흔한 상품 1번은 없다
        assertThat(ids(hoodie)).containsExactly(4L, 2L, 3L, 5L);
        assertThat(hoodie.get("items").get(0).get("isNew").asBoolean()).isTrue();
        assertThat(hoodie.get("items").get(1).get("isNew").asBoolean()).isFalse();
        assertThat(hoodie.get("items").get(1).get("averageRating").asDouble()).isEqualTo(4.8);
        assertThat(hoodie.get("items").get(1).get("reviewCount").asInt()).isEqualTo(10);
        assertThat(sections.get(1).get("subType").asString()).isEqualTo("COAT");
        assertThat(ids(sections.get(1))).containsExactly(12L);
        assertThat(sections.get(2).get("subType").asString()).isEqualTo("DENIM");
    }

    @Test
    void 상품을_본_회원은_본_세부_유형_구역만_받는다() {
        view(3, 2);

        Res r = clientFor(3).get("/api/rankings/picks");

        assertThat(r.body().get("personalized").asBoolean()).isTrue();
        JsonNode sections = r.body().get("sections");
        assertThat(sections).hasSize(1);
        assertThat(sections.get(0).get("subType").asString()).isEqualTo("HOODIE");
        assertThat(sections.get(0).get("reason").asString()).isEqualTo("VIEWED");
        assertThat(ids(sections.get(0))).doesNotContain(1L);
    }

    @Test
    void 이미_산_상품은_빠지고_다_취소한_구매는_빼지_않는다() {
        view(3, 5);
        purchase(3, 901, 2, 0);
        purchase(3, 902, 3, 1);

        JsonNode hoodie = clientFor(3).get("/api/rankings/picks").body().get("sections").get(0);

        assertThat(ids(hoodie)).doesNotContain(2L).contains(3L);
    }

    @Test
    void 구매만_있어도_그_세부_유형이_관심이다() {
        // 코트는 11번이 흔한 상품이고 12번은 샀으므로 후보로 13번을 더한다
        stat(jdbc, 13, "COAT", 0);
        purchase(3, 901, 12, 0);

        JsonNode sections = clientFor(3).get("/api/rankings/picks").body().get("sections");

        assertThat(sections).hasSize(1);
        assertThat(sections.get(0).get("subType").asString()).isEqualTo("COAT");
        assertThat(ids(sections.get(0))).containsExactly(13L);
    }

    @Test
    void 기록이_없는_회원은_대체_구역이다() {
        assertThat(clientFor(3).get("/api/rankings/picks").body().get("personalized").asBoolean()).isFalse();
    }

    @Test
    void 카드가_없는_상품은_뺀다() {
        products.hide(4);

        JsonNode hoodie = newClient().get("/api/rankings/picks").body().get("sections").get(0);

        assertThat(ids(hoodie)).containsExactly(2L, 3L, 5L);
    }

    @Test
    void 동기화한_적이_없으면_503이고_카드를_받지_못해도_503이다() {
        products.down(true);
        Res down = newClient().get("/api/rankings/picks");
        assertThat(down.status()).isEqualTo(503);
        assertThat(down.body().get("code").asString()).isEqualTo("PRODUCT_UNAVAILABLE");

        jdbc.sql("TRUNCATE rating_baseline").update();
        Res notReady = newClient().get("/api/rankings/picks");
        assertThat(notReady.status()).isEqualTo(503);
        assertThat(notReady.body().get("code").asString()).isEqualTo("RANKING_NOT_READY");
    }

    @Test
    void 삼십일_전_조회는_관심에_넣지_않는다() {
        jdbc.sql("INSERT INTO member_views (member_id, product_id, view_date) VALUES (3, 2, ?)")
                .param(today.minusDays(30)).update();
        jdbc.sql("INSERT INTO member_views (member_id, product_id, view_date) VALUES (3, 11, ?)")
                .param(today.minusDays(29)).update();

        JsonNode sections = clientFor(3).get("/api/rankings/picks").body().get("sections");

        assertThat(sections).hasSize(1);
        assertThat(sections.get(0).get("subType").asString()).isEqualTo("COAT");
    }
}
