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

    @Test
    void I5_번호로_회원_이름을_찾는다() {
        long id = signUp("a@fitory.com", "Test1234!");

        Res r = newClient().get("/internal/members/" + id);

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("id").asLong()).isEqualTo(id);
        assertThat(r.body().get("name").asString()).isEqualTo("홍길동");
    }

    @Test
    void I6_없는_번호는_404다() {
        Res r = newClient().get("/internal/members/999999");

        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("NOT_FOUND");
    }

    @Test
    void I7_탈퇴한_회원은_404다() {
        long id = signUp("a@fitory.com", "Test1234!");
        login("a@fitory.com", "Test1234!");
        assertThat(client.delete("/api/members/me", java.util.Map.of("currentPassword", "Test1234!")).status())
                .isEqualTo(204);

        assertThat(newClient().get("/internal/members/" + id).status()).isEqualTo(404);
    }
}
