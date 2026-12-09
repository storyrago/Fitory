package com.fitory.member.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.support.IntegrationTest;
import com.fitory.member.support.TestClient.Res;
import org.junit.jupiter.api.Test;

class InternalMemberApiTest extends IntegrationTest {

    @Test
    void I1_이메일로_회원_번호를_찾는다() {
        long id = signUp("a@fitory.com", "Test1234!");

        Res r = newClient().get("/internal/members?email=a@fitory.com");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("id").asLong()).isEqualTo(id);
    }

    @Test
    void I2_앞뒤_공백과_대소문자를_무시한다() {
        long id = signUp("a@fitory.com", "Test1234!");

        Res r = newClient().get("/internal/members?email=%20A@Fitory.COM%20");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("id").asLong()).isEqualTo(id);
    }

    @Test
    void I3_없는_이메일은_404다() {
        Res r = newClient().get("/internal/members?email=none@fitory.com");

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("NOT_FOUND");
    }

    @Test
    void I4_이메일이_없으면_400이다() {
        assertThat(newClient().get("/internal/members").status()).isEqualTo(400);
    }
}
