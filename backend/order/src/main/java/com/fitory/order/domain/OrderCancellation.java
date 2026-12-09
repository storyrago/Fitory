package com.fitory.order.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** 취소 신청 한 건. 상태를 바꾸는 쪽은 먼저 주문 행을 잠근다. */
@Entity
@Table(name = "order_cancellations")
public class OrderCancellation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private Long memberId;

    @Enumerated(EnumType.STRING)
    private CancellationStatus status;

    @Enumerated(EnumType.STRING)
    private CancelReason reasonCode;

    private String reasonDetail;
    private int refundAmount;
    private boolean shippingFeeDeducted;
    private String rejectReason;
    private boolean workflowStarted;
    private Instant requestedAt;
    private Instant decidedAt;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "order_cancellation_lines", joinColumns = @JoinColumn(name = "cancellation_id"))
    private List<CancellationLine> lines = new ArrayList<>();

    protected OrderCancellation() {}

    public static OrderCancellation request(long orderId, long memberId, List<CancellationLine> lines,
                                            CancelReason reasonCode, String reasonDetail, RefundQuote quote,
                                            Instant now) {
        OrderCancellation c = new OrderCancellation();
        c.orderId = orderId;
        c.memberId = memberId;
        c.status = CancellationStatus.REQUESTED;
        c.reasonCode = reasonCode;
        c.reasonDetail = reasonDetail;
        c.refundAmount = quote.refundAmount();
        c.shippingFeeDeducted = quote.shippingFeeDeducted();
        c.workflowStarted = false;
        c.requestedAt = now;
        c.createdAt = now;
        c.updatedAt = now;
        c.lines.addAll(lines);
        return c;
    }

    public boolean isRequested() {
        return status == CancellationStatus.REQUESTED;
    }

    public boolean isInProgress() {
        return status == CancellationStatus.REQUESTED || status == CancellationStatus.APPROVED;
    }

    public void approve(Instant now) {
        decide(CancellationStatus.APPROVED, now);
    }

    public void reject(String reason, Instant now) {
        decide(CancellationStatus.REJECTED, now);
        rejectReason = reason;
    }

    public void withdraw(Instant now) {
        decide(CancellationStatus.WITHDRAWN, now);
    }

    /** 취소 워크플로의 마지막 단계. 이미 완료면 아무것도 하지 않는다(액티비티가 다시 실행될 수 있다). */
    public boolean complete(Instant now) {
        if (status == CancellationStatus.COMPLETED) {
            return false;
        }
        if (status != CancellationStatus.APPROVED) {
            throw new IllegalStateException("승인된 취소만 완료할 수 있습니다: " + id + " " + status);
        }
        status = CancellationStatus.COMPLETED;
        completedAt = now;
        updatedAt = now;
        return true;
    }

    private void decide(CancellationStatus next, Instant now) {
        if (!isRequested()) {
            throw new IllegalStateException("이미 결정된 취소입니다: " + id + " " + status);
        }
        status = next;
        decidedAt = now;
        updatedAt = now;
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Long getMemberId() { return memberId; }
    public CancellationStatus getStatus() { return status; }
    public CancelReason getReasonCode() { return reasonCode; }
    public String getReasonDetail() { return reasonDetail; }
    public int getRefundAmount() { return refundAmount; }
    public boolean isShippingFeeDeducted() { return shippingFeeDeducted; }
    public String getRejectReason() { return rejectReason; }
    public boolean isWorkflowStarted() { return workflowStarted; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public List<CancellationLine> getLines() { return lines; }
}
