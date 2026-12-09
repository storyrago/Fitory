package com.fitory.member.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.member.domain.Member;
import com.fitory.member.domain.MemberRepository;
import com.fitory.member.support.IntegrationTest;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

/** 엔티티 매핑이 실제 테이블과 맞는지 확인한다. */
class MemberRepositoryTest extends IntegrationTest {

    @Autowired
    MemberRepository members;

    private Member newMember(String email) {
        return Member.join(email, "hash", "이름", "01012345678", Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void 저장하면_번호가_채워지고_이메일로_찾을_수_있다() {
        Member saved = members.saveAndFlush(newMember("a@fitory.com"));

        assertThat(saved.getId()).isNotNull();
        Member found = members.findByEmail("a@fitory.com").orElseThrow();
        assertThat(found.getId()).isEqualTo(saved.getId());
        assertThat(found.getName()).isEqualTo("이름");
        assertThat(found.isActive()).isTrue();
        assertThat(found.getCreatedAt()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(members.existsByEmail("a@fitory.com")).isTrue();
        assertThat(members.existsByEmail("b@fitory.com")).isFalse();
    }

    @Test
    void 같은_이메일을_저장하면_DB_유일_제약에_걸린다() {
        members.saveAndFlush(newMember("a@fitory.com"));
        assertThatThrownBy(() -> members.saveAndFlush(newMember("a@fitory.com")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 탈퇴_상태를_저장하면_개인정보가_비워진_채_행이_남는다() {
        Member saved = members.saveAndFlush(newMember("a@fitory.com"));
        saved.withdraw(Instant.parse("2026-02-01T00:00:00Z"));
        members.saveAndFlush(saved);

        Member found = members.findById(saved.getId()).orElseThrow();
        assertThat(found.isActive()).isFalse();
        assertThat(found.getEmail()).isNull();
        assertThat(members.existsByEmail("a@fitory.com")).isFalse();
        assertThat(members.count()).isEqualTo(1);
    }
}
