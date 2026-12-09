package com.fitory.member.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.domain.MemberRole;
import com.fitory.member.infra.security.JwtKeyStore;
import com.fitory.member.infra.security.TokenService;
import com.fitory.member.support.IntegrationTest;
import com.fitory.member.support.TestClient.Res;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;

class AuthApiTest extends IntegrationTest {

    @Autowired
    JwtKeyStore keys;

    private final Duration ttl = Duration.ofHours(2);

    private Res loginRes(String email, String password) {
        return client.post("/api/auth/login", Map.of("email", email, "password", password));
    }

    @Test
    void 로그인하면_httpOnly_쿠키가_발급된다() {
        signUp("a@fitory.com", "Test1234!");
        Res r = loginRes("a@fitory.com", "Test1234!");
        assertThat(r.status()).isEqualTo(204);
        assertThat(r.setCookies().getFirst())
                .startsWith("access_token=")
                .contains("HttpOnly").contains("SameSite=Lax").contains("Path=/").contains("Max-Age=7200");
    }

    @Test
    void 없는_이메일과_틀린_비밀번호는_같은_응답을_받는다() {
        signUp("a@fitory.com", "Test1234!");
        Res wrongPassword = loginRes("a@fitory.com", "Wrong1234!");
        Res unknownEmail = loginRes("nobody@fitory.com", "Test1234!");
        assertThat(wrongPassword.status()).isEqualTo(401);
        assertThat(unknownEmail.status()).isEqualTo(401);
        assertThat(wrongPassword.body().get("code").asString()).isEqualTo("LOGIN_FAILED");
        assertThat(wrongPassword.body()).isEqualTo(unknownEmail.body());
    }

    @Test
    void 쿠키_없이_보호된_주소를_호출하면_401이다() {
        Res r = client.post("/api/auth/logout", null);
        assertThat(r.status()).isEqualTo(401);
        assertThat(r.body().get("code").asString()).isEqualTo("LOGIN_REQUIRED");
    }

    @Test
    void 로그아웃하면_쿠키가_지워진다() {
        signUp("a@fitory.com", "Test1234!");
        login("a@fitory.com", "Test1234!");
        Res r = client.post("/api/auth/logout", null);
        assertThat(r.status()).isEqualTo(204);
        assertThat(r.setCookies().getFirst()).startsWith("access_token=;").contains("Max-Age=0");
        assertThat(client.post("/api/auth/logout", null).status()).isEqualTo(401);
    }

    @Test
    void 다른_키로_서명한_토큰은_거부한다(@TempDir Path dir) {
        long id = signUp("a@fitory.com", "Test1234!");
        JwtKeyStore other = new JwtKeyStore(dir);
        TokenService forged = new TokenService(other.privateKey(), other.publicKey(), Clock.systemUTC(), ttl);
        client.cookie("access_token=" + forged.issue(id, MemberRole.USER));
        assertThat(client.post("/api/auth/logout", null).status()).isEqualTo(401);
    }

    @Test
    void 만료된_토큰은_거부한다() {
        long id = signUp("a@fitory.com", "Test1234!");
        Clock past = Clock.fixed(Instant.now().minus(Duration.ofHours(3)), ZoneOffset.UTC);
        TokenService old = new TokenService(keys.privateKey(), keys.publicKey(), past, ttl);
        client.cookie("access_token=" + old.issue(id, MemberRole.USER));
        assertThat(client.post("/api/auth/logout", null).status()).isEqualTo(401);
    }

    @Test
    void 탈퇴한_회원의_토큰은_거부한다() {
        signUp("a@fitory.com", "Test1234!");
        login("a@fitory.com", "Test1234!");
        jdbc.sql("""
                UPDATE members SET status = 'WITHDRAWN', email = NULL, password_hash = NULL,
                       name = NULL, phone = NULL, withdrawn_at = now()""").update();
        assertThat(client.post("/api/auth/logout", null).status()).isEqualTo(401);
    }

    @Test
    void 공개_키를_PEM으로_제공한다() {
        Res r = client.get("/internal/auth/public-key");
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.text()).isEqualTo(keys.publicKeyPem());
    }
}
