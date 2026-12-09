package com.fitory.order.application;

import com.fitory.order.domain.CancelReason;
import com.fitory.order.domain.CancellationStatus;
import java.time.Instant;
import java.util.List;

public record AdminCancellationItem(long id, long orderId, long memberId, CancellationStatus status,
                                    CancelReason reasonCode, String reasonDetail, int refundAmount,
                                    boolean shippingFeeDeducted, String rejectReason, Instant requestedAt,
                                    Instant decidedAt, Instant completedAt, List<AdminCancellationLine> lines) {
}
