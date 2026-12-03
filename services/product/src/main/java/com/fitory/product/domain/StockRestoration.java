package com.fitory.product.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** 주문 취소 건 하나의 재고 복구 기록. */
@Entity
@Table(name = "stock_restorations")
public class StockRestoration {

    @Id
    private Long cancellationId;

    private Long orderId;
    private Instant createdAt;

    @ElementCollection
    @CollectionTable(name = "stock_restoration_items", joinColumns = @JoinColumn(name = "cancellation_id"))
    private List<ReservedLine> lines = new ArrayList<>();

    protected StockRestoration() {}

    public static StockRestoration record(long cancellationId, long orderId, List<ReservedLine> lines, Instant now) {
        StockRestoration r = new StockRestoration();
        r.cancellationId = cancellationId;
        r.orderId = orderId;
        r.createdAt = now;
        r.lines.addAll(lines);
        return r;
    }

    public Long getCancellationId() { return cancellationId; }
    public Long getOrderId() { return orderId; }
    public Instant getCreatedAt() { return createdAt; }
    public List<ReservedLine> getLines() { return lines; }
}
