package com.fitory.product.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** 주문 하나의 재고 차감 기록. 행은 저장소의 insertIfAbsent로만 만든다. */
@Entity
@Table(name = "stock_reservations")
public class StockReservation {

    @Id
    private Long orderId;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    private Instant createdAt;
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "stock_reservation_items", joinColumns = @JoinColumn(name = "order_id"))
    private List<ReservedLine> lines = new ArrayList<>();

    protected StockReservation() {}

    public boolean isReserved() {
        return status == ReservationStatus.DEDUCTED || status == ReservationStatus.RESTORED;
    }

    public boolean needsRestore() {
        return status == ReservationStatus.DEDUCTED;
    }

    public void addLines(List<ReservedLine> reserved) {
        if (status != ReservationStatus.DEDUCTED || !lines.isEmpty()) {
            throw new IllegalStateException("차감한 품목은 차감 직후 한 번만 기록한다: " + orderId);
        }
        lines.addAll(reserved);
    }

    public void markRestored(Instant now) {
        if (status != ReservationStatus.DEDUCTED) {
            throw new IllegalStateException("차감한 주문만 되돌릴 수 있다: " + orderId + " " + status);
        }
        status = ReservationStatus.RESTORED;
        updatedAt = now;
    }

    public Long getOrderId() { return orderId; }
    public ReservationStatus getStatus() { return status; }
    public List<ReservedLine> getLines() { return lines; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
