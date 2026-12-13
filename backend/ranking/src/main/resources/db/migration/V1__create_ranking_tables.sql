-- 상품별 통계 스냅숏. 5분마다 product와 review에서 받아 통째로 바꾼다. 판매 중인 상품만 있다
CREATE TABLE product_stats (
    product_id   bigint PRIMARY KEY,
    category     varchar(10) NOT NULL CHECK (category IN ('TOP', 'OUTER', 'BOTTOM')),
    sub_type     varchar(30) NOT NULL,
    -- 출시일(등록 시각의 서울 날짜)
    launched_at  date NOT NULL,
    -- 오늘을 포함한 최근 30일 순판매량
    sales_30d    int NOT NULL CHECK (sales_30d >= 0),
    -- 숨기지 않은 후기 수와 별점 합
    review_count int NOT NULL CHECK (review_count >= 0),
    rating_sum   bigint NOT NULL CHECK (rating_sum >= 0),
    synced_at    timestamptz NOT NULL
);

-- 베스트: 판매량 내림차순, 같으면 번호순
CREATE INDEX product_stats_sales_idx ON product_stats (sales_30d DESC, product_id);

-- 보정 평점 기준값. 동기화 때 다시 계산한다. 행이 없으면 아직 한 번도 동기화하지 못한 것이다
CREATE TABLE rating_baseline (
    id          smallint PRIMARY KEY CHECK (id = 1),
    -- C: 전체 별점 평균
    mean_rating numeric(3, 2) NOT NULL,
    -- m: 후기가 있는 상품의 후기 수 중앙값
    prior_count int NOT NULL CHECK (prior_count >= 1),
    synced_at   timestamptz NOT NULL
);

-- 상품 상세 조회. 회원·상품·날짜마다 한 줄이다. 날짜는 서울 시간이다
CREATE TABLE member_views (
    member_id  bigint NOT NULL,
    product_id bigint NOT NULL,
    view_date  date NOT NULL,
    PRIMARY KEY (member_id, product_id, view_date)
);

CREATE INDEX member_views_date_idx ON member_views (view_date);

-- 구매. 주문 확정 이벤트의 주문 줄마다 한 줄이다
CREATE TABLE member_purchases (
    order_line_id      bigint PRIMARY KEY,
    member_id          bigint NOT NULL,
    product_id         bigint NOT NULL,
    quantity           int NOT NULL CHECK (quantity > 0),
    cancelled_quantity int NOT NULL DEFAULT 0,
    confirmed_at       timestamptz NOT NULL,
    CONSTRAINT member_purchases_cancelled CHECK (cancelled_quantity BETWEEN 0 AND quantity)
);

CREATE INDEX member_purchases_member_idx ON member_purchases (member_id, confirmed_at);
CREATE INDEX member_purchases_confirmed_idx ON member_purchases (confirmed_at);

-- 처리한 Kafka 이벤트. 같은 이벤트가 다시 오면 아무것도 하지 않는다
CREATE TABLE processed_events (
    event_id     uuid PRIMARY KEY,
    processed_at timestamptz NOT NULL
);
