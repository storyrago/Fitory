package com.fitory.ranking.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.support.IntegrationTest;
import com.fitory.ranking.support.TestClient;
import com.fitory.ranking.support.TestClient.Res;
import com.fitory.ranking.support.TestKeys;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SecurityApiTest extends IntegrationTest {

    @Test
    void 조회_기록은_로그인이_필요하다() {
        Res anonymous = newClient().post("/api/rankings/views", Map.of("productId", 1));
        assertThat(anonymous.status()).isEqualTo(401);
        assertThat(anonymous.body().get("code").asString()).isEqualTo("LOGIN_REQUIRED");

        TestClient expired = newClient();
        expired.cookie(TestKeys.expiredCookieFor(3));
        assertThat(expired.post("/api/rankings/views", Map.of("productId", 1)).status()).isEqualTo(401);
    }
}
