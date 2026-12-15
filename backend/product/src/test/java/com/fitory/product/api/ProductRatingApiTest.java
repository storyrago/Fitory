package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.application.RatingBaselineService;
import com.fitory.product.domain.RatingBaseline;
import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

class ProductRatingApiTest extends IntegrationTest {

    @Autowired
    RatingBaselineService baselines;

    private long brand;
    private long none1;
    private long single5;
    private long many45;
    private long many30;
    private long none2;

    private static List<Long> ids(Res r) {
        List<Long> ids = new ArrayList<>();
        r.body().get("items").forEach(item -> ids.add(item.get("id").asLong()));
        return ids;
    }

    private static JsonNode item(Res r, long id) {
        for (JsonNode item : r.body().get("items")) {
            if (item.get("id").asLong() == id) {
                return item;
            }
        }
        throw new AssertionError("목록에 없는 상품: " + id);
    }

    @BeforeEach
    void setUp() {
        brand = brand("브랜드");
        none1 = product(brand, "TOP", "SHIRT", "후기 없음 1", 10000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        single5 = product(brand, "TOP", "SHIRT", "후기 1개 5점", 10000, 0, "ON_SALE", "2026-01-02T00:00:00Z");
        many45 = product(brand, "TOP", "SHIRT", "후기 10개 평균 4.5", 10000, 0, "ON_SALE", "2026-01-03T00:00:00Z");
        many30 = product(brand, "TOP", "SHIRT", "후기 10개 평균 3.0", 10000, 0, "ON_SALE", "2026-01-04T00:00:00Z");
        none2 = product(brand, "TOP", "SHIRT", "후기 없음 2", 10000, 0, "ON_SALE", "2026-01-05T00:00:00Z");
        long stopped = product(brand, "TOP", "SHIRT", "판매 정지", 10000, 0, "STOPPED", "2026-01-06T00:00:00Z");
        reviewStats(single5, 1, 5);
        reviewStats(many45, 10, 45);
        reviewStats(many30, 10, 30);
        // 판매 정지 상품의 후기는 기준값에 들어가지 않는다
        reviewStats(stopped, 10, 10);
        baselines.refresh();
    }

    @Test
    void 기준값은_판매_중_상품의_후기로_계산한다() {
        RatingBaseline b = baselines.current();

        assertThat(b.averageRating()).isEqualByComparingTo("3.81");
        assertThat(b.priorCount()).isEqualTo(10);
    }

    @Test
    void 목록_항목에_브랜드_번호_상태_별점_평균_후기_수를_싣는다() {
        Res r = client.get("/api/products?category=TOP");

        JsonNode reviewed = item(r, many45);
        assertThat(reviewed.get("brandId").asLong()).isEqualTo(brand);
        assertThat(reviewed.get("status").asString()).isEqualTo("ON_SALE");
        assertThat(reviewed.get("ratingAverage").asDouble()).isEqualTo(4.5);
        assertThat(reviewed.get("reviewCount").asInt()).isEqualTo(10);

        JsonNode empty = item(r, none1);
        assertThat(empty.get("ratingAverage").isNull()).isTrue();
        assertThat(empty.get("reviewCount").asInt()).isZero();
    }

    @Test
    void 별점순은_보정_평점_내림차순이고_후기가_없으면_전체_평균으로_친다() {
        // 보정 평점: 4.5×10개 → 4.155, 5점 1개 → 3.918, 후기 없음 → 3.81, 3.0×10개 → 3.405
        // 후기 없는 두 상품은 후기 수(0)가 같으므로 번호순이다
        assertThat(ids(client.get("/api/products?category=TOP&sort=rating_desc")))
                .containsExactly(many45, single5, none1, none2, many30);
    }

    @Test
    void 기준값이_없으면_C는_4이고_m은_1로_정렬한다() {
        jdbc.sql("DELETE FROM product_rating_baseline").update();

        // 보정 평점: 4.5×10개 → 4.45, 5점 1개 → 4.5, 후기 없음 → 4.0, 3.0×10개 → 3.09
        assertThat(ids(client.get("/api/products?category=TOP&sort=rating_desc")))
                .containsExactly(single5, many45, none1, none2, many30);
    }
}
