package com.fitory.review.application.member;

/** member가 없다고 답한 회원(탈퇴 포함). */
public class MemberNotFoundException extends RuntimeException {

    public MemberNotFoundException(long memberId) {
        super("member에 없는 회원입니다: " + memberId);
    }
}
