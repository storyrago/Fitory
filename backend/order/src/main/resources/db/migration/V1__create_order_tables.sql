CREATE TABLE cart_items (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id  bigint NOT NULL,
    variant_id bigint NOT NULL,
    quantity   int NOT NULL CHECK (quantity BETWEEN 1 AND 10),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    -- 같은 옵션을 다시 담으면 줄을 늘리지 않고 수량을 더한다
    UNIQUE (member_id, variant_id)
);

CREATE TABLE orders (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- 주문서 화면이 만든 번호. 결제하기를 두 번 눌러도 주문은 하나다
    request_id       uuid NOT NULL UNIQUE,
    member_id        bigint NOT NULL,
    status           varchar(20) NOT NULL CHECK (status IN ('PROCESSING', 'CONFIRMED', 'FAILED')),
    failure_reason   varchar(30) CHECK (failure_reason IN ('OUT_OF_STOCK', 'PAYMENT_DECLINED', 'TIMEOUT')),
    items_amount     int NOT NULL CHECK (items_amount > 0),
    shipping_fee     int NOT NULL CHECK (shipping_fee >= 0),
    total_amount     int NOT NULL,
    from_cart        boolean NOT NULL,
    -- 주문 워크플로를 시작했는가. false로 오래 남은 주문은 스케줄러가 다시 시작한다
    workflow_started boolean NOT NULL,
    -- 주문 당시 배송지 복사본
    recipient        varchar(50) NOT NULL,
    phone            varchar(11) NOT NULL,
    zipcode          varchar(10) NOT NULL,
    address1         varchar(200) NOT NULL,
    address2         varchar(200),
    created_at       timestamptz NOT NULL,
    updated_at       timestamptz NOT NULL,
    CONSTRAINT orders_total_amount CHECK (total_amount = items_amount + shipping_fee),
    CONSTRAINT orders_failure_reason_only_when_failed CHECK ((status = 'FAILED') = (failure_reason IS NOT NULL))
);

CREATE INDEX orders_member_idx ON orders (member_id, created_at DESC, id DESC);
CREATE INDEX orders_workflow_not_started_idx ON orders (created_at) WHERE NOT workflow_started;

-- 주문 당시 상품 정보 복사본. 상품이 바뀌거나 지워져도 주문 기록은 그대로다
CREATE TABLE order_lines (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id     bigint NOT NULL REFERENCES orders (id),
    product_id   bigint NOT NULL,
    variant_id   bigint NOT NULL,
    brand_name   varchar(100) NOT NULL,
    product_name varchar(200) NOT NULL,
    size_label   varchar(20) NOT NULL,
    image_path   varchar(255),
    unit_price   int NOT NULL CHECK (unit_price > 0),
    quantity     int NOT NULL CHECK (quantity BETWEEN 1 AND 10),
    UNIQUE (order_id, variant_id)
);
