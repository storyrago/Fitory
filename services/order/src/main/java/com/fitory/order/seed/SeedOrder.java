package com.fitory.order.seed;

import com.fitory.order.domain.OrderLine;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** 시드로 넣을 확정 주문 한 건. */
public record SeedOrder(UUID requestId, Instant placedAt, Instant confirmedAt, List<OrderLine> lines) {
}
