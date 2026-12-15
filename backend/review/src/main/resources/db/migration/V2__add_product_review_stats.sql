-- 5-A 상품별 후기 합계. 숨기지 않은 후기만 센다. 후기를 쓰고 고치고 지우고 숨기는 트랜잭션에서 함께 고치고 버전을 1 올린다.
-- product가 지금 합계와 버전을 REVIEW_STATS_CHANGED로 받아 사본을 둔다(버전이 클 때만 덮어쓴다)
CREATE TABLE product_review_stats (
    product_id   bigint PRIMARY KEY,
    review_count int NOT NULL CHECK (review_count >= 0),
    rating_sum   int NOT NULL CHECK (rating_sum >= 0),
    version      bigint NOT NULL CHECK (version >= 1)
);

-- 합계 이벤트의 aggregate_id는 상품 번호다(Kafka 키)
ALTER TABLE review_outbox DROP CONSTRAINT review_outbox_type_check;
ALTER TABLE review_outbox ADD CONSTRAINT review_outbox_type_check
    CHECK (type IN ('REVIEW_FIT_MARKED', 'REVIEW_STATS_CHANGED'));

-- 이미 있는 후기로 합계를 채운다(버전 1)
INSERT INTO product_review_stats (product_id, review_count, rating_sum, version)
SELECT product_id, count(*), sum(rating), 1
FROM reviews
WHERE NOT hidden
GROUP BY product_id;

-- 상품마다 합계 이벤트를 하나씩 아웃박스에 넣는다. 서버가 뜨면 발행기가 보내고 product가 받는다
INSERT INTO review_outbox (id, aggregate_id, type, payload, created_at)
SELECT e.id, e.product_id, 'REVIEW_STATS_CHANGED',
       jsonb_build_object('eventId', e.id, 'type', 'REVIEW_STATS_CHANGED',
                          'occurredAt', to_char(now() AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"'),
                          'productId', e.product_id, 'reviewCount', e.review_count,
                          'ratingSum', e.rating_sum, 'version', e.version),
       now()
FROM (SELECT gen_random_uuid() AS id, s.* FROM product_review_stats s) e;
