package com.fitory.member.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.application.MemberService;
import com.fitory.member.infra.AdminAccountInitializer;
import com.fitory.member.support.IntegrationTest;
import com.fitory.member.support.TestClient.Res;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.json.JsonMapper;

class MemberRoleApiTest extends IntegrationTest {

    @Autowired
    MemberService service;

    /** 로그인 응답의 access_token 쿠키에서 토큰 가운데 부분(클레임)의 role을 읽는다. */
    private String loginAndReadRoleClaim(String email, String password) {
        Res r = client.post("/api/auth/login", Map.of("email", email, "password", password));
        assertThat(r.status()).isEqualTo(204);
        String cookie = r.setCookies().stream().filter(s -> s.startsWith("access_token=")).findFirst().orElseThrow();
        String token = cookie.substring("access_token=".length(), cookie.indexOf(';'));
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        return new JsonMapper().readTree(payload).get("role").asString();
    }

    @Test
    void 일반_회원의_토큰과_내_정보에는_USER_역할이_있다() {
        signUp("a@fitory.com", "Test1234!");

        assertThat(loginAndReadRoleClaim("a@fitory.com", "Test1234!")).isEqualTo("USER");
        assertThat(client.get("/api/members/me").body().get("role").asString()).isEqualTo("USER");
    }

    @Test
    void 관리자의_토큰과_내_정보에는_ADMIN_역할이_있다() {
        new AdminAccountInitializer(service, " Admin@Fitory.com ", "Admin1234!").run(null);

        assertThat(loginAndReadRoleClaim("admin@fitory.com", "Admin1234!")).isEqualTo("ADMIN");
        assertThat(client.get("/api/members/me").body().get("role").asString()).isEqualTo("ADMIN");
    }
}
