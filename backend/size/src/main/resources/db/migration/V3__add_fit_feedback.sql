-- 2-B 핏 표시. 사용자가 기준 옷을 입어 본 느낌이며 추천 가중치에만 쓴다. NULL이면 표시 없음.
-- included(계산에 넣기/빼기)와 따로 움직인다
ALTER TABLE reference_garments
    ADD COLUMN fit_feedback    varchar(10) CHECK (fit_feedback IN ('LOOSE', 'GOOD', 'TIGHT')),
    ADD COLUMN fit_feedback_at timestamptz;
