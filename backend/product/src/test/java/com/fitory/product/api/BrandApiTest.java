package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import org.junit.jupiter.api.Test;

class BrandApiTest extends IntegrationTest {

    @Test
    void 브랜드_번호와_이름을_돌려준다() {
        long id = brand("노던 웍스");

        Res r = client.get("/api/brands/" + id);

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("id").asLong()).isEqualTo(id);
        assertThat(r.body().get("name").asString()).isEqualTo("노던 웍스");
    }

    @Test
    void 없는_브랜드는_404다() {
        Res r = client.get("/api/brands/999");

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("BRAND_NOT_FOUND");
        assertThat(r.body().get("message").asString()).isEqualTo("브랜드를 찾을 수 없습니다.");
    }
}
