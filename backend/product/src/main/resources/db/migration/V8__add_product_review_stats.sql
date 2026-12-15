-- 5-A 별점 사본. review가 보낸 REVIEW_STATS_CHANGED의 지금 합계를 버전이 클 때만 덮어쓴다.
-- review가 꺼져 있어도 목록은 이 값으로 별점을 보여 준다. 다른 서비스 값의 사본이라 products 외래 키를 두지 않는다
CREATE TABLE product_review_stats (
    product_id   bigint PRIMARY KEY,
    review_count int NOT NULL CHECK (review_count >= 0),
    rating_sum   int NOT NULL CHECK (rating_sum >= 0),
    version      bigint NOT NULL CHECK (version >= 1)
);
