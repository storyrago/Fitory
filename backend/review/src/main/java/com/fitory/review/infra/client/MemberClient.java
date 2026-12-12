package com.fitory.review.infra.client;

/** member의 내부 API. 404면 MemberNotFoundException, 그 밖의 실패는 MemberUnavailableException. */
public interface MemberClient {

    String name(long memberId);
}
