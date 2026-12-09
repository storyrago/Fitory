package com.fitory.member.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 필드 이름은 Spring Boot가 컬럼 이름으로 바꿔 준다(passwordHash → password_hash). */
@Entity
@Table(name = "members")
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;
    private String passwordHash;
    private String name;
    private String phone;

    @Enumerated(EnumType.STRING)
    private MemberStatus status;

    @Enumerated(EnumType.STRING)
    private MemberRole role;

    private Instant termsAgreedAt;
    private Instant createdAt;
    private Instant withdrawnAt;

    /** JPA가 DB에서 읽어 올 때 쓰는 생성자. */
    protected Member() {}

    private Member(String email, String passwordHash, String name, String phone, MemberRole role, Instant now) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        this.phone = phone;
        this.status = MemberStatus.ACTIVE;
        this.role = role;
        this.termsAgreedAt = now;
        this.createdAt = now;
    }

    public static Member join(String email, String passwordHash, String name, String phone, Instant now) {
        return new Member(email, passwordHash, name, phone, MemberRole.USER, now);
    }

    /** 시작할 때 설정값으로 만드는 관리자. 이름과 전화번호는 필수 컬럼이라 고정값을 넣는다. */
    public static Member joinAdmin(String email, String passwordHash, Instant now) {
        return new Member(email, passwordHash, "관리자", "01000000000", MemberRole.ADMIN, now);
    }

    public boolean isActive() {
        return status == MemberStatus.ACTIVE;
    }

    /** 이메일은 바꿀 수 없다. */
    public void changeProfile(String name, String phone, String passwordHash) {
        this.name = name;
        this.phone = phone;
        this.passwordHash = passwordHash;
    }

    /** 탈퇴하면 개인정보를 비운다. 주문 기록이 가리킬 수 있게 행과 번호는 남긴다. */
    public void withdraw(Instant now) {
        this.email = null;
        this.passwordHash = null;
        this.name = null;
        this.phone = null;
        this.status = MemberStatus.WITHDRAWN;
        this.withdrawnAt = now;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public MemberStatus getStatus() { return status; }
    public MemberRole getRole() { return role; }
    public Instant getTermsAgreedAt() { return termsAgreedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getWithdrawnAt() { return withdrawnAt; }
}
