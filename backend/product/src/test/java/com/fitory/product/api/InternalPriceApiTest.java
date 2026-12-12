package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InternalPriceApiTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";

    private long productId;

    @BeforeEach
    void setUp() {
        productId = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 59000, 0, "ON_SALE", AT);
        priceHistory(productId, 59000, 0, AT, null);
    }

    private long historyCount() {
        return jdbc.sql("SELECT count(*) FROM price_histories WHERE product_id = ?").param(productId)
                .query(Long.class).single();
    }

    @Test
    void 가격을_바꾸면_새_가격을_돌려주고_이력이_남는다() {
        Res r = client.put("/internal/products/" + productId + "/price", "{\"listPrice\": 59000, \"discountRate\": 30}");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("id").asLong()).isEqualTo(productId);
        assertThat(r.body().get("listPrice").asInt()).isEqualTo(59000);
        assertThat(r.body().get("discountRate").asInt()).isEqualTo(30);
        assertThat(r.body().get("salePrice").asInt()).isEqualTo(41300);
        assertThat(historyCount()).isEqualTo(2);
        assertThat(client.get("/api/products/" + productId).body().get("salePrice").asInt()).isEqualTo(41300);
    }

    @Test
    void 같은_가격이면_200이고_이력이_늘지_않는다() {
        Res r = client.put("/internal/products/" + productId + "/price", "{\"listPrice\": 59000, \"discountRate\": 0}");

        assertThat(r.status()).isEqualTo(200);
        assertThat(historyCount()).isEqualTo(1);
    }

    @Test
    void 범위를_벗어난_값과_빠진_값은_400이다() {
        Res rate = client.put("/internal/products/" + productId + "/price", "{\"listPrice\": 59000, \"discountRate\": 100}");
        Res price = client.put("/internal/products/" + productId + "/price", "{\"listPrice\": 0, \"discountRate\": 10}");
        Res missing = client.put("/internal/products/" + productId + "/price", "{\"discountRate\": 10}");
        Res broken = client.put("/internal/products/" + productId + "/price", "{가격");

        assertThat(rate.status()).isEqualTo(400);
        assertThat(rate.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("discountRate");
        assertThat(price.status()).isEqualTo(400);
        assertThat(price.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("listPrice");
        assertThat(missing.status()).isEqualTo(400);
        assertThat(broken.status()).isEqualTo(400);
        assertThat(broken.body().get("code").asString()).isEqualTo("INVALID_INPUT");
        assertThat(historyCount()).isEqualTo(1);
    }

    @Test
    void 없는_상품은_404다() {
        Res r = client.put("/internal/products/999999/price", "{\"listPrice\": 10000, \"discountRate\": 0}");

        assertThat(r.status()).isEqualTo(404);
    }
}
