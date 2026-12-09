package com.fitory.member.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.support.IntegrationTest;
import com.fitory.member.support.TestClient.Res;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SignUpApiTest extends IntegrationTest {

    private Map<String, Object> request() {
        Map<String, Object> m = new HashMap<>();
        m.put("email", "a@fitory.com");
        m.put("password", "Test1234!");
        m.put("name", "홍길동");
        m.put("phone", "01012345678");
        m.put("termsAgreed", true);
        return m;
    }

    @Test
    void 가입하면_201과_회원_번호를_받는다() {
        Res r = client.post("/api/members", request());
        assertThat(r.status()).isEqualTo(201);
        assertThat(r.body().get("id").asLong()).isPositive();
        String hash = jdbc.sql("SELECT password_hash FROM members").query(String.class).single();
        assertThat(hash).startsWith("$2").doesNotContain("Test1234!");
    }

    @Test
    void 이미_가입된_이메일이면_409와_오류_형식을_받는다() {
        client.post("/api/members", request());
        Res r = client.post("/api/members", request());
        assertThat(r.status()).isEqualTo(409);
        assertThat(r.body().get("code").asString()).isEqualTo("EMAIL_ALREADY_EXISTS");
        assertThat(r.body().get("message").asString()).isEqualTo("이미 가입된 이메일입니다.");
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("email");
    }

    @Test
    void 이메일은_대소문자를_구분하지_않는다() {
        client.post("/api/members", request());
        Map<String, Object> upper = request();
        upper.put("email", "A@Fitory.com");
        assertThat(client.post("/api/members", upper).status()).isEqualTo(409);
    }

    @Test
    void 비밀번호_규칙을_어기면_400이고_password_필드_오류가_온다() {
        Map<String, Object> req = request();
        req.put("password", "abcd1234");
        Res r = client.post("/api/members", req);
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("INVALID_INPUT");
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("password");
    }

    @Test
    void 약관에_동의하지_않으면_400이다() {
        Map<String, Object> req = request();
        req.put("termsAgreed", false);
        Res r = client.post("/api/members", req);
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("termsAgreed");
    }

    @Test
    void 이메일_형식이나_휴대폰_번호가_틀리면_400이다() {
        Map<String, Object> req = request();
        req.put("email", "not-an-email");
        req.put("phone", "010-1234-5678");
        Res r = client.post("/api/members", req);
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("fieldErrors").size()).isEqualTo(2);
    }

    @Test
    void 이메일_중복_확인은_가입_여부를_알려_준다() {
        assertThat(client.get("/api/members/email-availability?email=a@fitory.com").body().get("available").asBoolean()).isTrue();
        client.post("/api/members", request());
        assertThat(client.get("/api/members/email-availability?email=a@fitory.com").body().get("available").asBoolean()).isFalse();
    }
}
