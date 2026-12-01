package com.fitory.payment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 주문 하나의 결제 기록. 행은 저장소의 insertIfAbsent로만 만든다. */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    private Long orderId;

    private Integer amount;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private String failureReason;
    private Instant createdAt;
    private Instant updatedAt;

    protected Payment() {}

    public boolean isApproved() {
        return status == PaymentStatus.PAID || status == PaymentStatus.REFUNDED;
    }

    /** 결제된 것만 환불한다. 거절, 이미 환불, 결제 전 취소는 그대로 둔다. */
    public boolean refund(Instant now) {
        if (status != PaymentStatus.PAID) {
            return false;
        }
        status = PaymentStatus.REFUNDED;
        updatedAt = now;
        return true;
    }

    public Long getOrderId() { return orderId; }
    public Integer getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
