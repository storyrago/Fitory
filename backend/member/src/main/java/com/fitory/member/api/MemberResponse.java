package com.fitory.member.api;

import com.fitory.member.domain.Member;
import com.fitory.member.domain.MemberRole;
import java.time.Instant;

/** 엔티티를 그대로 내보내지 않는다. 비밀번호 해시 같은 값이 응답에 섞이지 않게 필요한 것만 옮겨 담는다. */
public record MemberResponse(long id, String email, String name, String phone, Instant createdAt, MemberRole role) {

    static MemberResponse from(Member m) {
        return new MemberResponse(m.getId(), m.getEmail(), m.getName(), m.getPhone(), m.getCreatedAt(), m.getRole());
    }
}
