-- 전부 취소된 주문. 일부만 취소된 주문은 CONFIRMED 그대로다
ALTER TABLE orders DROP CONSTRAINT orders_status_check;
ALTER TABLE orders ADD CONSTRAINT orders_status_check
    CHECK (status IN ('PROCESSING', 'CONFIRMED', 'FAILED', 'CANCELLED'));

-- 신청 가능 수량 = quantity - cancelled_quantity - cancel_requested_quantity
ALTER TABLE order_lines
    ADD COLUMN cancel_requested_quantity int NOT NULL DEFAULT 0,
    ADD COLUMN cancelled_quantity        int NOT NULL DEFAULT 0,
    ADD CONSTRAINT order_lines_cancel_quantities CHECK (
        cancel_requested_quantity >= 0 AND cancelled_quantity >= 0
        AND cancel_requested_quantity + cancelled_quantity <= quantity);

CREATE TABLE order_cancellations (
    id                    bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id              bigint NOT NULL REFERENCES orders (id),
    member_id             bigint NOT NULL,
    status                varchar(20) NOT NULL CHECK (status IN
                              ('REQUESTED', 'APPROVED', 'COMPLETED', 'REJECTED', 'WITHDRAWN')),
    reason_code           varchar(30) NOT NULL CHECK (reason_code IN
                              ('CHANGED_MIND', 'WRONG_SIZE_OR_COLOR', 'WRONG_PRODUCT', 'FOUND_CHEAPER', 'OTHER')),
    reason_detail         varchar(200),
    -- 신청할 때 계산한 값. 진행 중인 취소가 하나뿐이라 승인까지 바뀌지 않는다
    refund_amount         int NOT NULL CHECK (refund_amount >= 0),
    shipping_fee_deducted boolean NOT NULL,
    reject_reason         varchar(200),
    -- 승인 뒤 취소 워크플로를 시작했는가. false로 오래 남은 APPROVED 건은 스케줄러가 다시 시작한다
    workflow_started      boolean NOT NULL,
    requested_at          timestamptz NOT NULL,
    decided_at            timestamptz,
    completed_at          timestamptz,
    created_at            timestamptz NOT NULL,
    updated_at            timestamptz NOT NULL,
    CONSTRAINT order_cancellations_reason_detail CHECK ((reason_code = 'OTHER') = (reason_detail IS NOT NULL)),
    CONSTRAINT order_cancellations_reject_reason CHECK ((status = 'REJECTED') = (reject_reason IS NOT NULL))
);

-- 한 주문에 진행 중인 취소는 하나뿐이다. 주문 행 잠금을 빠뜨린 코드가 생겨도 DB가 막는다
CREATE UNIQUE INDEX order_cancellations_in_progress_idx
    ON order_cancellations (order_id) WHERE status IN ('REQUESTED', 'APPROVED');
CREATE INDEX order_cancellations_status_idx ON order_cancellations (status, requested_at, id);
CREATE INDEX order_cancellations_workflow_not_started_idx
    ON order_cancellations (decided_at) WHERE status = 'APPROVED' AND NOT workflow_started;

CREATE TABLE order_cancellation_lines (
    cancellation_id bigint NOT NULL REFERENCES order_cancellations (id),
    order_line_id   bigint NOT NULL REFERENCES order_lines (id),
    variant_id      bigint NOT NULL,
    quantity        int NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (cancellation_id, order_line_id)
);
