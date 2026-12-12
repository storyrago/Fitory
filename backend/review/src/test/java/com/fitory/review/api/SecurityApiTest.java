package com.fitory.review.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.support.IntegrationTest;
import com.fitory.review.support.TestClient.Res;
import org.junit.jupiter.api.Test;

class SecurityApiTest extends IntegrationTest {

    @Test
    void 로그인하지_않고_내_후기를_부르면_401이다() {
        Res r = newClient().get("/api/reviews/me");

        assertThat(r.status()).isEqualTo(401);
        assertThat(r.body().get("code").asString()).isEqualTo("LOGIN_REQUIRED");
    }

    @Test
    void 상품_후기_목록은_로그인_없이_부른다() {
        assertThat(newClient().get("/api/reviews?productId=1").status()).isNotEqualTo(401);
    }

    @Test
    void 쓰기는_로그인이_필요하다() {
        assertThat(newClient().post("/api/reviews", java.util.Map.of()).status()).isEqualTo(401);
    }
}
