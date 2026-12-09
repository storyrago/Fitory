package com.fitory.member.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** 구현은 Spring Data가 만든다. 메서드 이름이 곧 조회 조건이다. */
public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByEmail(String email);

    boolean existsByEmail(String email);
}
