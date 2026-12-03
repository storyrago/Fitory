package com.fitory.order.api;

import com.fitory.order.domain.CancelReason;
import com.fitory.order.domain.CancellationStatus;
import com.fitory.order.domain.OrderCancellation;
import java.time.Instant;
import java.util.List;

public record CancellationResponse(long id, CancellationStatus status, CancelReason reasonCode, String reasonDetail,
                                   int refundAmount, boolean shippingFeeDeducted, String rejectReason,
                                   Instant requestedAt, Instant decidedAt, Instant completedAt,
                                   List<CancellationLineResponse> lines) {

    static CancellationResponse from(OrderCancellation c) {
        return new CancellationResponse(c.getId(), c.getStatus(), c.getReasonCode(), c.getReasonDetail(),
                c.getRefundAmount(), c.isShippingFeeDeducted(), c.getRejectReason(), c.getRequestedAt(),
                c.getDecidedAt(), c.getCompletedAt(), c.getLines().stream().map(CancellationLineResponse::from).toList());
    }
}
