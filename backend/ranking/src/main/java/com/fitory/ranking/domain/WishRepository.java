package com.fitory.ranking.domain;

import java.time.Instant;

public interface WishRepository {

    /**
     * 이벤트 시각이 마지막으로 반영한 시각보다 늦을 때만 찜 상태를 바꾼다. 찜이면 찜한 시각도 바꾼다. 바꿨으면 true.
     * 처음 보는 회원·상품이면 줄을 만든다(풀기가 먼저 와도 만든다).
     */
    boolean apply(long memberId, long productId, boolean wished, Instant at);

    /** 마지막 이벤트가 before보다 앞선 줄을 지우고 지운 수를 돌려준다. */
    int deleteBefore(Instant before);
}
