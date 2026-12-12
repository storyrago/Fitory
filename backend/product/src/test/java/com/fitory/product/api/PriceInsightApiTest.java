package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class PriceInsightApiTest extends IntegrationTest {

    private final LocalDate today = LocalDate.now(BusinessTime.ZONE);

    private String instantDaysAgo(int days) {
        return BusinessTime.startOfDay(today.minusDays(days)).toString();
    }

    private static List<String> kinds(JsonNode reasons) {
        List<String> kinds = new ArrayList<>();
        reasons.forEach(r -> kinds.add(r.get("kind").asString()));
        return kinds;
    }

    @Test
    void 할인_사유와_근거_수치와_가격_이력을_돌려준다() {
        long p = product(brand("브랜드"), "BOTTOM", "DENIM", "데님", 59000, 30, "ON_SALE", instantDaysAgo(200));
        priceHistory(p, 59000, 0, instantDaysAgo(200), instantDaysAgo(120));
        priceHistory(p, 59000, 30, instantDaysAgo(120), null);
        variant(p, "28", 1, 40, Map.of());
        variant(p, "30", 2, 0, Map.of());
        variant(p, "32", 3, 40, Map.of());

        Res r = client.get("/api/products/" + p + "/price-insight");

        assertThat(r.status()).isEqualTo(200);
        JsonNode body = r.body();
        assertThat(body.get("evaluated").asBoolean()).isTrue();
        assertThat(kinds(body.get("reasons"))).containsExactly("OVERSTOCK", "BROKEN_SIZES", "LONG_DISCOUNT");
        JsonNode overstock = body.get("reasons").get(0);
        assertThat(overstock.get("stock").asInt()).isEqualTo(80);
        assertThat(overstock.get("sold30Days").asInt()).isZero();
        assertThat(overstock.get("daysOfSupply").isNull()).isTrue();
        assertThat(overstock.get("compareDays").asInt()).isEqualTo(90);
        assertThat(overstock.get("compareSeason").isNull()).isTrue();
        JsonNode broken = body.get("reasons").get(1);
        assertThat(broken.get("soldOut").get(0).asString()).isEqualTo("30");
        assertThat(broken.get("available")).hasSize(2);
        JsonNode longDiscount = body.get("reasons").get(2);
        assertThat(longDiscount.get("windowDays").asInt()).isEqualTo(90);
        assertThat(longDiscount.get("fullPriceDays").asInt()).isZero();

        JsonNode history = body.get("priceHistory");
        assertThat(history).hasSize(2);
        assertThat(history.get(0).get("from").asString()).isEqualTo(today.minusDays(200).toString());
        assertThat(history.get(0).get("to").asString()).isEqualTo(today.minusDays(120).toString());
        assertThat(history.get(0).get("salePrice").asInt()).isEqualTo(59000);
        assertThat(history.get(1).get("to").isNull()).isTrue();
        assertThat(history.get(1).get("salePrice").asInt()).isEqualTo(41300);
    }

    @Test
    void 최근_판매가_많으면_재고_정리가_아니다() {
        long p = product(brand("브랜드"), "BOTTOM", "DENIM", "데님", 59000, 10, "ON_SALE", instantDaysAgo(200));
        priceHistory(p, 59000, 0, instantDaysAgo(200), instantDaysAgo(5));
        priceHistory(p, 59000, 10, instantDaysAgo(5), null);
        long v = variant(p, "30", 1, 60, Map.of());
        sales(v, today.minusDays(3).toString(), 40);
        // 집계 기간 밖의 판매는 세지 않는다
        sales(v, today.minusDays(40).toString(), 500);

        JsonNode body = client.get("/api/products/" + p + "/price-insight").body();

        assertThat(kinds(body.get("reasons"))).isEmpty();
        assertThat(body.get("evaluated").asBoolean()).isTrue();
    }

    @Test
    void 판매_중지_상품은_판단하지_않고_가격_이력만_준다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 20, "STOPPED", instantDaysAgo(100));
        priceHistory(p, 39900, 20, instantDaysAgo(100), null);
        variant(p, "M", 1, 0, Map.of());
        variant(p, "L", 2, 5, Map.of());

        JsonNode body = client.get("/api/products/" + p + "/price-insight").body();

        assertThat(body.get("evaluated").asBoolean()).isFalse();
        assertThat(body.get("reasons")).isEmpty();
        assertThat(body.get("priceHistory")).hasSize(1);
    }

    @Test
    void 없는_상품은_404다() {
        assertThat(client.get("/api/products/999999/price-insight").status()).isEqualTo(404);
    }
}
