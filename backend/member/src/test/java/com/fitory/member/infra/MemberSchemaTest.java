package com.fitory.member.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.member.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

class MemberSchemaTest extends IntegrationTest {

    private long insertMember(String email) {
        return jdbc.sql("""
                INSERT INTO members (email, password_hash, name, phone, status, terms_agreed_at, created_at)
                VALUES (?, 'hash', '이름', '01012345678', 'ACTIVE', now(), now()) RETURNING id""")
                .param(email).query(Long.class).single();
    }

    private void insertAddress(long memberId, boolean isDefault) {
        jdbc.sql("""
                INSERT INTO addresses (member_id, label, recipient, phone, zipcode, address1, is_default, created_at)
                VALUES (?, '집', '수령인', '01012345678', '04524', '서울시 중구', ?, now())""")
                .param(memberId).param(isDefault).update();
    }

    @Test
    void 같은_이메일은_두_번_저장할_수_없다() {
        insertMember("a@fitory.com");
        assertThatThrownBy(() -> insertMember("a@fitory.com")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void ACTIVE_회원은_개인정보가_비어_있을_수_없다() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO members (status, terms_agreed_at, created_at) VALUES ('ACTIVE', now(), now())""").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 탈퇴_회원은_이메일_없이_여러_명_저장된다() {
        String sql = "INSERT INTO members (status, terms_agreed_at, created_at, withdrawn_at) VALUES ('WITHDRAWN', now(), now(), now())";
        jdbc.sql(sql).update();
        jdbc.sql(sql).update();
        assertThat(jdbc.sql("SELECT count(*) FROM members").query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void 휴대폰_번호는_10자리에서_11자리여야_한다() {
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO members (email, password_hash, name, phone, status, terms_agreed_at, created_at)
                VALUES ('a@fitory.com', 'hash', '이름', '0101234', 'ACTIVE', now(), now())""").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 기본_배송지는_회원당_하나만_있을_수_있다() {
        long memberId = insertMember("a@fitory.com");
        insertAddress(memberId, true);
        assertThatThrownBy(() -> insertAddress(memberId, true)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void 기본이_아닌_배송지는_여러_개_있을_수_있다() {
        long memberId = insertMember("a@fitory.com");
        insertAddress(memberId, true);
        insertAddress(memberId, false);
        insertAddress(memberId, false);
        assertThat(jdbc.sql("SELECT count(*) FROM addresses").query(Long.class).single()).isEqualTo(3);
    }
}
