package com.fitory.member.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class MemberTest {

    private final Instant joinedAt = Instant.parse("2026-01-01T00:00:00Z");

    private Member joined() {
        return Member.join("a@fitory.com", "hash", "이름", "01012345678", joinedAt);
    }

    @Test
    void 가입하면_ACTIVE_상태이고_약관_동의_시각이_기록된다() {
        Member m = joined();
        assertThat(m.isActive()).isTrue();
        assertThat(m.getTermsAgreedAt()).isEqualTo(joinedAt);
        assertThat(m.getCreatedAt()).isEqualTo(joinedAt);
    }

    @Test
    void 탈퇴하면_개인정보가_비워지고_가입일은_남는다() {
        Member m = joined();
        Instant now = Instant.parse("2026-02-01T00:00:00Z");

        m.withdraw(now);

        assertThat(m.isActive()).isFalse();
        assertThat(m.getStatus()).isEqualTo(MemberStatus.WITHDRAWN);
        assertThat(m.getEmail()).isNull();
        assertThat(m.getPasswordHash()).isNull();
        assertThat(m.getName()).isNull();
        assertThat(m.getPhone()).isNull();
        assertThat(m.getCreatedAt()).isEqualTo(joinedAt);
        assertThat(m.getWithdrawnAt()).isEqualTo(now);
    }

    @Test
    void 회원정보를_바꿔도_이메일은_그대로다() {
        Member m = joined();
        m.changeProfile("새이름", "01099998888", "newhash");
        assertThat(m.getEmail()).isEqualTo("a@fitory.com");
        assertThat(m.getName()).isEqualTo("새이름");
        assertThat(m.getPhone()).isEqualTo("01099998888");
        assertThat(m.getPasswordHash()).isEqualTo("newhash");
    }
}
