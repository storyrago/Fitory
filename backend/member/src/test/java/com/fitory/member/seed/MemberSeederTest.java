package com.fitory.member.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.member.application.MemberService;
import com.fitory.member.domain.Member;
import com.fitory.member.domain.MemberRepository;
import com.fitory.member.support.IntegrationTest;
import java.time.Instant;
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

    private int login(String email) {
        return newClient().post("/api/auth/login", Map.of("email", email, "password", "Test1234!")).status();
    }

    @Test
    void S1_가상_회원과_테스트_계정과_시연_회원을_만든다() {
        new MemberSeeder(members, encoder, 5).run(null);

        assertThat(members.count()).isEqualTo(9);
        assertThat(login("test@fitory.com")).isEqualTo(204);
        assertThat(login("demo-none@fitory.com")).isEqualTo(204);
        assertThat(login("demo-usual@fitory.com")).isEqualTo(204);
        assertThat(login("demo-multi@fitory.com")).isEqualTo(204);
    }

    @Test
    void S2_회원이_이미_있으면_아무것도_하지_않는다() {
        new MemberSeeder(members, encoder, 5).run(null);
        new MemberSeeder(members, encoder, 5).run(null);
        assertThat(members.count()).isEqualTo(9);
    }

    @Test
    void S3_테스트_계정만_있는_DB에는_시연_회원만_추가한다() {
        members.save(Member.join("test@fitory.com", encoder.encode("Test1234!"), "테스트회원", "01012345678",
                Instant.parse("2026-01-01T00:00:00Z")));

        new MemberSeeder(members, encoder, 5).run(null);

        assertThat(members.count()).isEqualTo(4);
        assertThat(login("demo-multi@fitory.com")).isEqualTo(204);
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
    void 관리자만_있으면_테스트_계정과_가상_회원과_시연_회원을_만든다() {
        service.createAdminIfAbsent("admin@fitory.com", "Admin1234!");

        new MemberSeeder(members, encoder, 5).run(null);

        assertThat(members.count()).isEqualTo(10);
        assertThat(login("test@fitory.com")).isEqualTo(204);
    }

    @Test
    void S4_관리자가_있어도_두_번_실행하면_회원_수가_그대로다() {
        service.createAdminIfAbsent("admin@fitory.com", "Admin1234!");

        new MemberSeeder(members, encoder, 5).run(null);
        new MemberSeeder(members, encoder, 5).run(null);

        assertThat(members.count()).isEqualTo(10);
    }
}
