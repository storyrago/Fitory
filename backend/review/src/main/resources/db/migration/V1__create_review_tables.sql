-- 후기 작성 자격. 주문 확정 이벤트를 받을 때 줄마다 만든다. 상품 정보는 그때 product에서 받아 복사한 값이다
CREATE TABLE review_eligibilities (
    order_line_id      bigint PRIMARY KEY,
    member_id          bigint NOT NULL,
    order_id           bigint NOT NULL,
    product_id         bigint NOT NULL,
    variant_id         bigint NOT NULL,
    brand_name         varchar(100) NOT NULL,
    product_name       varchar(200) NOT NULL,
    -- 구매한 사이즈 이름
    size_label         varchar(20) NOT NULL,
    quantity           int NOT NULL CHECK (quantity > 0),
    cancelled_quantity int NOT NULL DEFAULT 0,
    confirmed_at       timestamptz NOT NULL,
    CONSTRAINT review_eligibilities_cancelled CHECK (cancelled_quantity BETWEEN 0 AND quantity)
);

-- 주문 상세 화면이 주문 번호로 줄마다의 후기 상태를 묻는다
CREATE INDEX review_eligibilities_order_idx ON review_eligibilities (order_id);

CREATE TABLE reviews (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- 주문 줄 하나에 후기 하나. 같은 줄에 동시에 두 번 써도 하나만 남는다
    order_line_id      bigint NOT NULL UNIQUE REFERENCES review_eligibilities (order_line_id),
    member_id          bigint NOT NULL,
    product_id         bigint NOT NULL,
    size_label         varchar(20) NOT NULL,
    -- 작성할 때 member에서 받은 이름을 가린 것(김*수). 회원이 이름을 바꿔도 그대로다
    author_name_masked varchar(50) NOT NULL,
    rating             smallint NOT NULL CHECK (rating BETWEEN 1 AND 5),
    content            varchar(1000) NOT NULL,
    -- 작성할 때 고른 핏. size의 fit_feedback과 같은 값 이름이다. NULL이면 고르지 않음
    fit                varchar(10) CHECK (fit IN ('LOOSE', 'GOOD', 'TIGHT')),
    -- 그 줄의 남은 수량이 0이 되면 true. 되돌리지 않는다
    hidden             boolean NOT NULL DEFAULT false,
    created_at         timestamptz NOT NULL,
    updated_at         timestamptz NOT NULL
);

-- 상품 상세 목록: 숨기지 않은 후기를 최신순으로
CREATE INDEX reviews_product_visible_idx ON reviews (product_id, created_at DESC) WHERE hidden = false;
-- 내 후기: 최신순
CREATE INDEX reviews_member_idx ON reviews (member_id, created_at DESC);

-- 후기 사진. 업로드 주소를 발급할 때 후기 번호 없이 만들고, 후기 저장 때 붙인다.
-- review_id가 NULL이면 아직 안 붙었거나 떨어진 사진이다. 하루가 지나면 정리 작업이 R2와 이 표에서 지운다
CREATE TABLE review_photos (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    review_id  bigint REFERENCES reviews (id) ON DELETE SET NULL,
    member_id  bigint NOT NULL,
    -- R2 파일 키. reviews/{회원 번호}/{UUID}.{확장자}
    object_key varchar(200) NOT NULL UNIQUE,
    -- 후기 안의 순서(0부터)
    position   smallint CHECK (position BETWEEN 0 AND 2),
    created_at timestamptz NOT NULL,
    CONSTRAINT review_photos_position UNIQUE (review_id, position)
);

CREATE INDEX review_photos_review_idx ON review_photos (review_id);
CREATE INDEX review_photos_orphan_idx ON review_photos (created_at) WHERE review_id IS NULL;

-- 다른 서비스에 알릴 후기 이벤트. order_outbox와 같은 형태다. aggregate_id는 주문 줄 번호이고 Kafka 키다
CREATE TABLE review_outbox (
    id           uuid PRIMARY KEY,
    aggregate_id bigint NOT NULL,
    type         varchar(40) NOT NULL CHECK (type IN ('REVIEW_FIT_MARKED')),
    payload      jsonb NOT NULL,
    created_at   timestamptz NOT NULL,
    published_at timestamptz
);

CREATE INDEX review_outbox_unpublished_idx ON review_outbox (created_at) WHERE published_at IS NULL;
CREATE INDEX review_outbox_published_idx ON review_outbox (published_at) WHERE published_at IS NOT NULL;

-- 처리한 Kafka 이벤트. 같은 이벤트가 다시 오면 아무것도 하지 않는다
CREATE TABLE processed_events (
    event_id     uuid PRIMARY KEY,
    processed_at timestamptz NOT NULL
);
