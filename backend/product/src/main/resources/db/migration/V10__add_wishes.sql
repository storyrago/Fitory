-- 5-A 찜. 회원·상품마다 한 줄이다. 찜 수는 products.wish_count에 같은 트랜잭션에서 더하고 뺀다
CREATE TABLE wishes (
    member_id  bigint NOT NULL,
    product_id bigint NOT NULL REFERENCES products (id),
    created_at timestamptz NOT NULL,
    PRIMARY KEY (member_id, product_id)
);

-- 내 찜 목록: 최근 찜한 순
CREATE INDEX wishes_member_idx ON wishes (member_id, created_at DESC);

-- 지금 찜해 둔 사람 수. 카드와 상세의 숫자이고 찜 많은순의 기준이다
ALTER TABLE products ADD COLUMN wish_count int NOT NULL DEFAULT 0 CHECK (wish_count >= 0);

CREATE INDEX products_wish_idx ON products (category, status, wish_count);

-- ranking에 알릴 찜 이벤트. review_outbox와 같은 형태다. aggregate_id는 상품 번호이고 Kafka 키다
CREATE TABLE product_outbox (
    id           uuid PRIMARY KEY,
    aggregate_id bigint NOT NULL,
    type         varchar(40) NOT NULL CHECK (type IN ('WISH_ADDED', 'WISH_REMOVED')),
    payload      jsonb NOT NULL,
    created_at   timestamptz NOT NULL,
    published_at timestamptz
);

CREATE INDEX product_outbox_unpublished_idx ON product_outbox (created_at) WHERE published_at IS NULL;
CREATE INDEX product_outbox_published_idx ON product_outbox (published_at) WHERE published_at IS NOT NULL;
