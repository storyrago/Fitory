-- 취소 건별 재고 복구 기록. 같은 취소 번호가 다시 와도 한 번만 되돌린다
CREATE TABLE stock_restorations (
    cancellation_id bigint PRIMARY KEY,
    order_id        bigint NOT NULL REFERENCES stock_reservations (order_id),
    created_at      timestamptz NOT NULL
);

CREATE INDEX stock_restorations_order_idx ON stock_restorations (order_id);

CREATE TABLE stock_restoration_items (
    cancellation_id bigint NOT NULL REFERENCES stock_restorations (cancellation_id),
    variant_id      bigint NOT NULL REFERENCES product_variants (id),
    quantity        int NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (cancellation_id, variant_id)
);
