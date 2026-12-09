-- 주문별 결제 기록. 같은 주문의 결제와 취소가 두 번 와도, 동시에 와도 이 행 하나를 기준으로 판단한다
CREATE TABLE payments (
    order_id       bigint PRIMARY KEY,
    amount         int CHECK (amount > 0),
    status         varchar(30) NOT NULL CHECK (status IN ('PAID', 'DECLINED', 'REFUNDED', 'CANCELLED_BEFORE_PAY')),
    failure_reason varchar(100),
    created_at     timestamptz NOT NULL,
    updated_at     timestamptz NOT NULL,
    -- 결제 전에 취소가 먼저 온 행만 금액이 없다
    CONSTRAINT payments_amount_present CHECK (status = 'CANCELLED_BEFORE_PAY' OR amount IS NOT NULL)
);
