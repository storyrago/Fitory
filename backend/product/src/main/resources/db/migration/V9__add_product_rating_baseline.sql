-- 5-A 별점순의 보정 평점 기준값(C, m). 서버가 뜰 때와 그 뒤 5분마다 판매 중 상품의 별점 사본으로 다시 계산한다.
-- 행이 없으면 C = 4.00, m = 1로 본다
CREATE TABLE product_rating_baseline (
    id             smallint PRIMARY KEY CHECK (id = 1),
    average_rating numeric(3, 2) NOT NULL,
    prior_count    int NOT NULL CHECK (prior_count >= 1),
    updated_at     timestamptz NOT NULL
);
