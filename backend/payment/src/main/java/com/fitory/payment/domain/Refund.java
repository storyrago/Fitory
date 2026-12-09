package com.fitory.payment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 주문 취소 건 하나의 환불 기록. */
@Entity
@Table(name = "refunds")
public class Refund {

    @Id
    private Long cancellationId;

    private Long orderId;
    private int amount;
    private Instant createdAt;

    protected Refund() {}

    public static Refund of(long cancellationId, long orderId, int amount, Instant now) {
        Refund r = new Refund();
        r.cancellationId = cancellationId;
        r.orderId = orderId;
        r.amount = amount;
        r.createdAt = now;
        return r;
    }

    public Long getCancellationId() { return cancellationId; }
    public Long getOrderId() { return orderId; }
    public int getAmount() { return amount; }
    public Instant getCreatedAt() { return createdAt; }
}
