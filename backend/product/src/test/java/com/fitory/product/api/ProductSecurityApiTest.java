package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient;
import com.fitory.product.support.TestClient.Res;
import com.fitory.product.support.TestKeys;
import org.junit.jupiter.api.Test;

class ProductSecurityApiTest extends IntegrationTest {

    @Test
    void 상품_목록_상세_브랜드는_로그인_없이_열린다() {
        long brand = brand("브랜드");
        long p = product(brand, "TOP", "SHIRT", "셔츠", 39000, 0, "ON_SALE", "2026-01-01T00:00:00Z");

        assertThat(client.get("/api/products?category=TOP").status()).isEqualTo(200);
        assertThat(client.get("/api/products/" + p).status()).isEqualTo(200);
        assertThat(client.get("/api/brands/" + brand).status()).isEqualTo(200);
        assertThat(client.get("/api/categories").status()).isEqualTo(200);
    }

    @Test
    void 찜과_내_찜_목록은_로그인이_필요하다() {
        Res list = client.get("/api/me/wishes");
        assertThat(list.status()).isEqualTo(401);
        assertThat(list.body().get("code").asString()).isEqualTo("LOGIN_REQUIRED");
        assertThat(list.body().get("message").asString()).isEqualTo("로그인이 필요합니다.");
        assertThat(client.put("/api/products/1/wish").status()).isEqualTo(401);
        assertThat(client.delete("/api/products/1/wish").status()).isEqualTo(401);

        TestClient expired = new TestClient(port());
        expired.cookie(TestKeys.expiredCookieFor(3));
        assertThat(expired.get("/api/me/wishes").status()).isEqualTo(401);
    }
}
