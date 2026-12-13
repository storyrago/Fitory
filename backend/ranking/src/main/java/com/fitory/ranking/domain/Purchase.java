package com.fitory.ranking.domain;

import java.time.Instant;

/** 주문 확정 이벤트의 주문 줄 하나. */
public record Purchase(long orderLineId, long memberId, long productId, int quantity, Instant confirmedAt) {
}
