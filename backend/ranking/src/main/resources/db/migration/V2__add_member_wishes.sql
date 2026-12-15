-- 5-A 찜. product의 wishlist-events로 받는다. 회원·상품마다 한 줄이고 풀어도 지우지 않고 상태로 남긴다.
-- 같은 회원·상품의 이벤트가 다시 보내기 등으로 순서가 바뀌어 와도 이벤트 시각이 늦은 쪽만 반영한다
CREATE TABLE member_wishes (
    member_id     bigint NOT NULL,
    product_id    bigint NOT NULL,
    -- 지금 찜해 둔 상태인지
    wished        boolean NOT NULL,
    -- 마지막으로 찜한 시각. 관심 점수는 찜한 지 30일 안인 것만 센다
    wished_at     timestamptz NOT NULL,
    -- 마지막으로 반영한 이벤트 시각. 이보다 오래되었거나 같은 이벤트는 무시한다
    last_event_at timestamptz NOT NULL,
    PRIMARY KEY (member_id, product_id)
);

CREATE INDEX member_wishes_last_event_idx ON member_wishes (last_event_at);
