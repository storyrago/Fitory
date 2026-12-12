package com.fitory.review.support;

import com.fitory.review.application.member.MemberUnavailableException;
import com.fitory.review.infra.client.MemberClient;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** member 대신 이름을 돌려준다. 넣지 않은 회원은 "김철수". */
public class FakeMemberClient implements MemberClient {

    private final Map<Long, String> names = new ConcurrentHashMap<>();
    private volatile boolean down;

    public void put(long memberId, String name) {
        names.put(memberId, name);
    }

    public void down(boolean down) {
        this.down = down;
    }

    public void reset() {
        names.clear();
        down = false;
    }

    @Override
    public String name(long memberId) {
        if (down) {
            throw new MemberUnavailableException("member가 응답하지 않습니다(테스트)", null);
        }
        return names.getOrDefault(memberId, "김철수");
    }
}
