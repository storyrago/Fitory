-- 다른 서비스에 알릴 주문 이벤트. 주문 상태를 바꾸는 트랜잭션에서 함께 쓰고, 발행기가 Kafka로 보낸 뒤 published_at을 채운다.
-- 보낸 뒤 기록하기 전에 order가 죽으면 다시 보낸다(최소 한 번 전달). 받는 쪽이 id로 중복을 거른다
CREATE TABLE order_outbox (
    -- 이벤트 번호. payload의 eventId와 같다
    id           uuid PRIMARY KEY,
    -- 주문 번호. Kafka 키라서 같은 주문의 이벤트는 같은 파티션에 순서대로 들어간다
    aggregate_id bigint NOT NULL,
    type         varchar(40) NOT NULL CHECK (type IN ('ORDER_CONFIRMED', 'ORDER_CANCELLATION_COMPLETED')),
    payload      jsonb NOT NULL,
    created_at   timestamptz NOT NULL,
    published_at timestamptz
);

-- 발행기는 아직 보내지 않은 행을 오래된 순서로 읽는다
CREATE INDEX order_outbox_unpublished_idx ON order_outbox (created_at) WHERE published_at IS NULL;
-- 정리 작업은 발행한 지 오래된 행을 지운다
CREATE INDEX order_outbox_published_idx ON order_outbox (published_at) WHERE published_at IS NOT NULL;
