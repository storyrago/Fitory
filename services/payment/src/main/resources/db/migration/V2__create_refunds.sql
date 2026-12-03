-- 취소 건별 환불 기록. 결제 기록(payments)은 PAID 그대로 두고, 환불한 금액은 이 표의 합계로 계산한다
CREATE TABLE refunds (
    cancellation_id bigint PRIMARY KEY,
    order_id        bigint NOT NULL REFERENCES payments (order_id),
    amount          int NOT NULL CHECK (amount > 0),
    created_at      timestamptz NOT NULL
);

CREATE INDEX refunds_order_idx ON refunds (order_id);
