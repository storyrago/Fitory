-- 주문별 재고 차감 기록. 같은 주문의 차감과 복구가 두 번 와도 이 행을 보고 한 번만 처리한다
CREATE TABLE stock_reservations (
    order_id   bigint PRIMARY KEY,
    status     varchar(30) NOT NULL CHECK (status IN
                   ('DEDUCTED', 'OUT_OF_STOCK', 'RESTORED', 'CANCELLED_BEFORE_DEDUCT')),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL
);

-- 무엇을 몇 개 뺐는지. 되돌릴 때 이 수량을 쓴다
CREATE TABLE stock_reservation_items (
    order_id   bigint NOT NULL REFERENCES stock_reservations (order_id),
    variant_id bigint NOT NULL REFERENCES product_variants (id),
    quantity   int NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, variant_id)
);
