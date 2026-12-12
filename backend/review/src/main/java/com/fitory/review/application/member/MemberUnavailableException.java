package com.fitory.review.application.member;

/** member가 응답하지 않거나 응답 형식이 어긋났다. 후기를 저장하지 않고 503으로 답한다. */
public class MemberUnavailableException extends RuntimeException {

    public MemberUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
