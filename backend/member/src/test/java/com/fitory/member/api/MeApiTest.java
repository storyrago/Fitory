package com.fitory.member.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.support.IntegrationTest;
import com.fitory.member.support.TestClient.Res;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MeApiTest extends IntegrationTest {

    private static final String ME = "/api/members/me";

    @BeforeEach
    void setUp() {
        signUp("a@fitory.com", "Test1234!");
        login("a@fitory.com", "Test1234!");
    }

    @Test
    void 가입하고_로그인한_뒤_쿠키로_내_정보를_조회한다() {
        Res r = client.get(ME);
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("email").asString()).isEqualTo("a@fitory.com");
        assertThat(r.body().get("name").asString()).isEqualTo("홍길동");
        assertThat(r.body().get("phone").asString()).isEqualTo("01012345678");
        assertThat(r.body().has("passwordHash")).isFalse();
    }

    @Test
    void 로그인하지_않으면_401이다() {
        assertThat(newClient().get(ME).status()).isEqualTo(401);
    }

    @Test
    void 이름과_휴대폰_번호를_바꿀_수_있다() {
        Res r = client.patch(ME, Map.of("currentPassword", "Test1234!", "name", "김영희", "phone", "01099998888"));
        assertThat(r.status()).isEqualTo(200);
        assertThat(client.get(ME).body().get("name").asString()).isEqualTo("김영희");
        assertThat(client.get(ME).body().get("phone").asString()).isEqualTo("01099998888");
    }

    @Test
    void 비밀번호를_바꾸면_새_비밀번호로만_로그인된다() {
        client.patch(ME, Map.of("currentPassword", "Test1234!", "name", "홍길동",
                "phone", "01012345678", "newPassword", "Changed5678!"));
        assertThat(newClient().post("/api/auth/login",
                Map.of("email", "a@fitory.com", "password", "Test1234!")).status()).isEqualTo(401);
        assertThat(newClient().post("/api/auth/login",
                Map.of("email", "a@fitory.com", "password", "Changed5678!")).status()).isEqualTo(204);
    }

    @Test
    void 현재_비밀번호가_틀리면_400이다() {
        Res r = client.patch(ME, Map.of("currentPassword", "Wrong1234!", "name", "김영희", "phone", "01099998888"));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("WRONG_CURRENT_PASSWORD");
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("currentPassword");
        assertThat(client.get(ME).body().get("name").asString()).isEqualTo("홍길동");
    }

    @Test
    void 새_비밀번호가_규칙에_맞지_않으면_400이다() {
        Res r = client.patch(ME, Map.of("currentPassword", "Test1234!", "name", "홍길동",
                "phone", "01012345678", "newPassword", "short"));
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("newPassword");
    }

    @Test
    void 탈퇴하면_개인정보와_배송지가_지워지고_로그인할_수_없다() {
        client.post(ME + "/addresses", Map.of("label", "집", "recipient", "홍길동", "phone", "01012345678",
                "zipcode", "04524", "address1", "서울시 중구"));

        Res r = client.delete(ME, Map.of("currentPassword", "Test1234!"));

        assertThat(r.status()).isEqualTo(204);
        assertThat(r.setCookies().getFirst()).startsWith("access_token=;");
        assertThat(jdbc.sql("SELECT count(*) FROM members WHERE status = 'WITHDRAWN' AND email IS NULL")
                .query(Long.class).single()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT count(*) FROM addresses").query(Long.class).single()).isZero();
        assertThat(newClient().post("/api/auth/login",
                Map.of("email", "a@fitory.com", "password", "Test1234!")).status()).isEqualTo(401);
    }

    @Test
    void 탈퇴한_이메일로_다시_가입할_수_있다() {
        client.delete(ME, Map.of("currentPassword", "Test1234!"));
        assertThat(signUp("a@fitory.com", "Test1234!")).isPositive();
        assertThat(jdbc.sql("SELECT count(*) FROM members").query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void 현재_비밀번호가_틀리면_탈퇴되지_않는다() {
        Res r = client.delete(ME, Map.of("currentPassword", "Wrong1234!"));
        assertThat(r.status()).isEqualTo(400);
        assertThat(client.get(ME).status()).isEqualTo(200);
    }
}
