package com.fitory.member.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.application.MemberService;
import com.fitory.member.domain.MemberRepository;
import com.fitory.member.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

class MemberSeederTest extends IntegrationTest {

    @Autowired
    MemberRepository members;

    @Autowired
    PasswordEncoder encoder;

    @Autowired
    MemberService service;

    @Test
    void 가상_회원과_테스트_계정을_만든다() {
        new MemberSeeder(members, encoder, 5).run(null);
        assertThat(members.count()).isEqualTo(6);
        assertThat(client.post("/api/auth/login",
                Map.of("email", "test@fitory.com", "password", "Test1234!")).status()).isEqualTo(204);
    }

    @Test
    void 회원이_이미_있으면_아무것도_하지_않는다() {
        new MemberSeeder(members, encoder, 5).run(null);
        new MemberSeeder(members, encoder, 5).run(null);
        assertThat(members.count()).isEqualTo(6);
    }

    @Test
    void 같은_설정이면_같은_데이터가_나온다() {
        new MemberSeeder(members, encoder, 5).run(null);
        String first = jdbc.sql("SELECT string_agg(email || name || phone, ',' ORDER BY id) FROM members")
                .query(String.class).single();
        jdbc.sql("TRUNCATE addresses, members RESTART IDENTITY").update();
        new MemberSeeder(members, encoder, 5).run(null);
        String second = jdbc.sql("SELECT string_agg(email || name || phone, ',' ORDER BY id) FROM members")
                .query(String.class).single();
        assertThat(second).isEqualTo(first);
    }

    @Test
    void 관리자만_있으면_테스트_계정과_가상_회원을_만든다() {
        service.createAdminIfAbsent("admin@fitory.com", "Admin1234!");

        new MemberSeeder(members, encoder, 5).run(null);

        assertThat(members.count()).isEqualTo(7);
        assertThat(client.post("/api/auth/login",
                Map.of("email", "test@fitory.com", "password", "Test1234!")).status()).isEqualTo(204);
    }

    @Test
    void 관리자가_있어도_두_번_실행하면_회원_수가_그대로다() {
        service.createAdminIfAbsent("admin@fitory.com", "Admin1234!");

        new MemberSeeder(members, encoder, 5).run(null);
        new MemberSeeder(members, encoder, 5).run(null);

        assertThat(members.count()).isEqualTo(7);
    }
}
