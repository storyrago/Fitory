package com.fitory.ranking.domain;

import java.time.Instant;
import java.util.Set;

public interface PurchaseRepository {

    boolean exists(long orderLineId);

    /** 같은 주문 줄이 이미 있으면 아무것도 하지 않는다. */
    void insertIfAbsent(Purchase purchase);

    /** 취소 수량을 더한다(구매 수량을 넘지 않게 자른다). 그 줄이 없으면 false. */
    boolean addCancelled(long orderLineId, int quantity);

    /** at보다 앞서 확정된 기록을 지우고 지운 수를 돌려준다. */
    int deleteBefore(Instant at);

    /** 회원이 산 상품 번호. 다 취소된 줄은 뺀다. */
    Set<Long> activeProductIds(long memberId);
}
