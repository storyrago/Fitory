-- 표준 사이즈표. 평소 사이즈 라벨을 몸 치수 범위로 바꾼다. Flyway가 넣는 기준 데이터다
CREATE TABLE size_charts (
    system varchar(20) NOT NULL
        CHECK (system IN ('KR_TOP_LETTER', 'KR_TOP_NUMBER', 'KR_BOTTOM_LETTER', 'KR_BOTTOM_INCH')),
    label  varchar(10) NOT NULL,
    item   varchar(20) NOT NULL CHECK (item IN ('CHEST', 'WAIST', 'HIP')),
    min_cm numeric(5,1) NOT NULL,
    max_cm numeric(5,1) NOT NULL,
    -- 값의 출처와 등급([2차], 가설 등). 값을 바꾸면 README 근거 표를 먼저 고친다
    source varchar(300) NOT NULL CHECK (source <> ''),
    PRIMARY KEY (system, label, item),
    CONSTRAINT size_charts_range CHECK (min_cm > 0 AND min_cm <= max_cm)
);

-- 몸 둘레 → 옷 둘레 여유분. 평소 사이즈를 가상의 옷으로 바꿀 때 쓴다
CREATE TABLE fit_eases (
    category   varchar(10) NOT NULL CHECK (category IN ('TOP', 'OUTER', 'BOTTOM')),
    fit        varchar(10) NOT NULL CHECK (fit IN ('SLIM', 'REGULAR', 'SEMI_OVER', 'OVER')),
    item       varchar(20) NOT NULL
        CHECK (item IN ('TOTAL_LENGTH', 'SHOULDER', 'CHEST', 'SLEEVE', 'WAIST', 'HIP', 'THIGH', 'RISE', 'HEM')),
    ease_cm    numeric(5,1) NOT NULL CHECK (ease_cm >= 0),
    source     varchar(300) NOT NULL CHECK (source <> ''),
    -- 출처가 없어 정한 값이면 true. 실사용 정확도는 검증하지 않았다
    hypothesis boolean NOT NULL,
    PRIMARY KEY (category, fit, item)
);

CREATE TABLE member_size_profiles (
    member_id     bigint PRIMARY KEY,
    top_system    varchar(20) CHECK (top_system IN ('KR_TOP_LETTER', 'KR_TOP_NUMBER')),
    top_label     varchar(10),
    bottom_system varchar(20) CHECK (bottom_system IN ('KR_BOTTOM_LETTER', 'KR_BOTTOM_INCH')),
    bottom_label  varchar(10),
    -- NULL이면 REGULAR로 본다
    usual_fit     varchar(10) CHECK (usual_fit IN ('SLIM', 'REGULAR', 'SEMI_OVER', 'OVER')),
    updated_at    timestamptz NOT NULL,
    CONSTRAINT member_size_profiles_top_pair CHECK ((top_system IS NULL) = (top_label IS NULL)),
    CONSTRAINT member_size_profiles_bottom_pair CHECK ((bottom_system IS NULL) = (bottom_label IS NULL))
);

-- 기준 옷. 주문 확정 이벤트를 받은 시점의 상품 정보 복사본이다. 상품이 나중에 바뀌어도 그대로다
CREATE TABLE reference_garments (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id          bigint NOT NULL,
    order_id           bigint NOT NULL,
    order_line_id      bigint NOT NULL UNIQUE,
    product_id         bigint NOT NULL,
    variant_id         bigint NOT NULL,
    brand_name         varchar(100) NOT NULL,
    product_name       varchar(200) NOT NULL,
    size_label         varchar(20) NOT NULL,
    category           varchar(10) NOT NULL CHECK (category IN ('TOP', 'OUTER', 'BOTTOM')),
    sub_type           varchar(30) NOT NULL CHECK (sub_type IN (
                           'SHORT_SLEEVE_TEE', 'LONG_SLEEVE_TEE', 'SHIRT', 'SWEATSHIRT', 'HOODIE', 'KNIT',
                           'JACKET', 'COAT', 'PADDING', 'JUMPER', 'CARDIGAN', 'VEST',
                           'DENIM', 'SLACKS', 'COTTON_PANTS', 'TRAINING_PANTS', 'SHORTS')),
    fit                varchar(10) NOT NULL CHECK (fit IN ('SLIM', 'REGULAR', 'SEMI_OVER', 'OVER')),
    shoulder_type      varchar(10) CHECK (shoulder_type IN ('NORMAL', 'DROP')),
    silhouette         varchar(10) CHECK (silhouette IN ('STRAIGHT', 'TAPERED', 'BOOTCUT', 'BALLOON', 'JOGGER')),
    quantity           int NOT NULL CHECK (quantity > 0),
    cancelled_quantity int NOT NULL DEFAULT 0,
    -- 사용자가 추천 계산에 넣었는가. 구매한 옷은 기본으로 모두 들어간다
    included           boolean NOT NULL DEFAULT true,
    purchased_at       timestamptz NOT NULL,
    CONSTRAINT reference_garments_cancelled CHECK (cancelled_quantity BETWEEN 0 AND quantity)
);

CREATE INDEX reference_garments_member_category_idx ON reference_garments (member_id, category);

CREATE TABLE reference_garment_measurements (
    garment_id bigint NOT NULL REFERENCES reference_garments (id) ON DELETE CASCADE,
    item       varchar(20) NOT NULL
        CHECK (item IN ('TOTAL_LENGTH', 'SHOULDER', 'CHEST', 'SLEEVE', 'WAIST', 'HIP', 'THIGH', 'RISE', 'HEM')),
    value_cm   numeric(5,1) NOT NULL CHECK (value_cm > 0),
    PRIMARY KEY (garment_id, item)
);

-- 근소할 때 고른 선호. 다음부터 근소하면 이 쪽을 추천으로 보여 준다
CREATE TABLE fit_preferences (
    member_id  bigint NOT NULL,
    category   varchar(10) NOT NULL CHECK (category IN ('TOP', 'OUTER', 'BOTTOM')),
    preference varchar(10) NOT NULL CHECK (preference IN ('SNUG', 'ROOMY')),
    PRIMARY KEY (member_id, category)
);

-- 처리한 Kafka 이벤트. 같은 이벤트가 다시 오면 아무것도 하지 않는다
CREATE TABLE processed_events (
    event_id     uuid PRIMARY KEY,
    processed_at timestamptz NOT NULL
);
