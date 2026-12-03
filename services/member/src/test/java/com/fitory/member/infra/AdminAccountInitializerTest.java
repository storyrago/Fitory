package com.fitory.member.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.application.MemberService;
import com.fitory.member.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class AdminAccountInitializerTest extends IntegrationTest {

    @Autowired
    MemberService service;

    private long count() {
        return jdbc.sql("SELECT count(*) FROM members").query(Long.class).single();
    }

    @Test
    void 관리자_계정이_없으면_만든다() {
        new AdminAccountInitializer(service, " Admin@Fitory.com ", "Admin1234!").run(null);

        Map<String, Object> row = jdbc.sql("SELECT email, role, status FROM members").query().singleRow();
        assertThat(row.get("email")).isEqualTo("admin@fitory.com");
        assertThat(row.get("role")).isEqualTo("ADMIN");
        assertThat(row.get("status")).isEqualTo("ACTIVE");
        assertThat(client.post("/api/auth/login",
                Map.of("email", "admin@fitory.com", "password", "Admin1234!")).status()).isEqualTo(204);
    }

    @Test
    void 두_번_실행해도_한_번만_만든다() {
        new AdminAccountInitializer(service, " Admin@Fitory.com ", "Admin1234!").run(null);
        new AdminAccountInitializer(service, " Admin@Fitory.com ", "Admin1234!").run(null);
        assertThat(count()).isEqualTo(1);
    }

    @Test
    void 같은_이메일의_일반_회원이_있으면_역할을_바꾸지_않는다() {
        signUp("admin@fitory.com", "Test1234!");

        new AdminAccountInitializer(service, " Admin@Fitory.com ", "Admin1234!").run(null);

        assertThat(count()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT role FROM members WHERE email = 'admin@fitory.com'")
                .query(String.class).single()).isEqualTo("USER");
    }

    @Test
    void 이메일이나_비밀번호가_비어_있으면_만들지_않는다() {
        new AdminAccountInitializer(service, "", "Admin1234!").run(null);
        new AdminAccountInitializer(service, "admin@fitory.com", "").run(null);
        assertThat(count()).isZero();
    }
}
