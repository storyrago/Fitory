package com.fitory.ranking.api;

import static com.fitory.ranking.support.RankingTestData.baseline;
import static com.fitory.ranking.support.RankingTestData.stat;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.support.IntegrationTest;
import com.fitory.ranking.support.Stats;
import com.fitory.ranking.support.TestClient.Res;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class BestApiTest extends IntegrationTest {

    @BeforeEach
    void ready() {
        baseline(jdbc, "4.00", 1);
    }

    private static List<Long> ids(Res r) {
        List<Long> ids = new ArrayList<>();
        r.body().get("items").forEach(i -> ids.add(i.get("product").get("id").asLong()));
        return ids;
    }

    private static List<Integer> ranks(Res r) {
        List<Integer> ranks = new ArrayList<>();
        r.body().get("items").forEach(i -> ranks.add(i.get("rank").asInt()));
        return ranks;
    }

    @Test
    void 최근_30일_판매량_내림차순이고_같으면_번호_순이다() {
        stat(jdbc, 1, "HOODIE", 10);
        stat(jdbc, 2, "HOODIE", 30);
        stat(jdbc, 3, "COAT", 30);
        stat(jdbc, 4, "DENIM", 0);

        Res r = newClient().get("/api/rankings");

        assertThat(r.status()).isEqualTo(200);
        assertThat(ids(r)).containsExactly(2L, 3L, 1L, 4L);
        assertThat(ranks(r)).containsExactly(1, 2, 3, 4);
        assertThat(r.body().get("page").asInt()).isEqualTo(1);
        assertThat(r.body().get("totalPages").asInt()).isEqualTo(1);
        JsonNode card = r.body().get("items").get(0).get("product");
        assertThat(card.get("brandName").asString()).isEqualTo("브랜드2");
        assertThat(card.get("salePrice").asInt()).isEqualTo(30000);
        assertThat(card.get("soldOut").asBoolean()).isFalse();
    }

    @Test
    void 카테고리와_세부_유형으로_거른다() {
        stat(jdbc, 1, "HOODIE", 10);
        stat(jdbc, 2, "HOODIE", 30);
        stat(jdbc, 3, "COAT", 30);
        stat(jdbc, 4, "SHIRT", 5);

        assertThat(ids(newClient().get("/api/rankings?category=TOP"))).containsExactly(2L, 1L, 4L);
        assertThat(ids(newClient().get("/api/rankings?category=TOP&subType=HOODIE"))).containsExactly(2L, 1L);
        assertThat(ids(newClient().get("/api/rankings?subType=COAT"))).containsExactly(3L);
    }

    @Test
    void 잘못된_조건은_400이다() {
        for (String query : List.of("category=TOP&subType=COAT", "category=SHOES", "subType=SANDAL", "page=0",
                "page=6", "page=abc")) {
            Res r = newClient().get("/api/rankings?" + query);
            assertThat(r.status()).as(query).isEqualTo(400);
            assertThat(r.body().get("code").asString()).as(query).isEqualTo("INVALID_INPUT");
        }
    }

    @Test
    void 한_페이지_20개이고_최대_5페이지다() {
        for (long id = 1; id <= 120; id++) {
            stat(jdbc, id, "HOODIE", 1000 - (int) id);
        }

        Res last = newClient().get("/api/rankings?page=5");

        assertThat(last.body().get("totalPages").asInt()).isEqualTo(5);
        assertThat(ranks(last)).hasSize(20).startsWith(81).endsWith(100);
        assertThat(ids(last).getFirst()).isEqualTo(81L);
    }

    @Test
    void 전체_페이지_수를_넘은_페이지는_빈_목록이다() {
        stat(jdbc, 1, "HOODIE", 10);

        Res r = newClient().get("/api/rankings?page=2");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("items")).isEmpty();
        assertThat(r.body().get("totalPages").asInt()).isEqualTo(1);
    }

    @Test
    void 평균_별점은_보정_전_값이고_후기가_없으면_null이다() {
        stat(jdbc, 1, "HOODIE", 10, 4, 17, Stats.OLD);
        stat(jdbc, 2, "HOODIE", 5);

        JsonNode items = newClient().get("/api/rankings").body().get("items");

        assertThat(items.get(0).get("averageRating").asDouble()).isEqualTo(4.3);
        assertThat(items.get(0).get("reviewCount").asInt()).isEqualTo(4);
        assertThat(items.get(1).get("averageRating").isNull()).isTrue();
        assertThat(items.get(1).get("reviewCount").asInt()).isZero();
    }

    @Test
    void 카드가_없는_상품은_빼고_순위는_다시_매기지_않는다() {
        stat(jdbc, 1, "HOODIE", 30);
        stat(jdbc, 2, "HOODIE", 20);
        stat(jdbc, 3, "HOODIE", 10);
        products.hide(2);

        Res r = newClient().get("/api/rankings");

        assertThat(ids(r)).containsExactly(1L, 3L);
        assertThat(ranks(r)).containsExactly(1, 3);
    }

    @Test
    void 동기화한_적이_없으면_503_RANKING_NOT_READY다() {
        jdbc.sql("TRUNCATE rating_baseline").update();

        Res r = newClient().get("/api/rankings");

        assertThat(r.status()).isEqualTo(503);
        assertThat(r.body().get("code").asString()).isEqualTo("RANKING_NOT_READY");
    }

    @Test
    void 카드를_받지_못하면_503_PRODUCT_UNAVAILABLE이다() {
        stat(jdbc, 1, "HOODIE", 30);
        products.down(true);

        Res r = newClient().get("/api/rankings");

        assertThat(r.status()).isEqualTo(503);
        assertThat(r.body().get("code").asString()).isEqualTo("PRODUCT_UNAVAILABLE");
    }
}
