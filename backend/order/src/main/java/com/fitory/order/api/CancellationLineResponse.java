package com.fitory.order.api;

import com.fitory.order.domain.CancellationLine;

public record CancellationLineResponse(long orderLineId, int quantity) {

    static CancellationLineResponse from(CancellationLine l) {
        return new CancellationLineResponse(l.getOrderLineId(), l.getQuantity());
    }
}
