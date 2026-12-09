-- 가상 데이터가 아니라 시스템이 동작하는 데 필요한 기준이다
INSERT INTO sub_types (code, category, name, sort_order) VALUES
    ('SHORT_SLEEVE_TEE', 'TOP', '반팔티', 1),
    ('LONG_SLEEVE_TEE', 'TOP', '긴팔티', 2),
    ('SHIRT', 'TOP', '셔츠', 3),
    ('SWEATSHIRT', 'TOP', '맨투맨', 4),
    ('HOODIE', 'TOP', '후드', 5),
    ('KNIT', 'TOP', '니트', 6),
    ('JACKET', 'OUTER', '자켓', 7),
    ('COAT', 'OUTER', '코트', 8),
    ('PADDING', 'OUTER', '패딩', 9),
    ('JUMPER', 'OUTER', '점퍼', 10),
    ('CARDIGAN', 'OUTER', '가디건', 11),
    ('VEST', 'OUTER', '베스트', 12),
    ('DENIM', 'BOTTOM', '데님', 13),
    ('SLACKS', 'BOTTOM', '슬랙스', 14),
    ('COTTON_PANTS', 'BOTTOM', '면바지', 15),
    ('TRAINING_PANTS', 'BOTTOM', '트레이닝', 16),
    ('SHORTS', 'BOTTOM', '반바지', 17);

-- 상의 6종과 아우터 6종. 베스트는 소매길이가 없다
INSERT INTO sub_type_measurement_items (sub_type, item, sort_order)
SELECT s.code, i.item, i.sort_order
FROM sub_types s
CROSS JOIN (VALUES ('TOTAL_LENGTH', 1), ('SHOULDER', 2), ('CHEST', 3), ('SLEEVE', 4)) AS i (item, sort_order)
WHERE s.category IN ('TOP', 'OUTER')
  AND NOT (s.code = 'VEST' AND i.item = 'SLEEVE');

-- 하의 5종
INSERT INTO sub_type_measurement_items (sub_type, item, sort_order)
SELECT s.code, i.item, i.sort_order
FROM sub_types s
CROSS JOIN (VALUES ('TOTAL_LENGTH', 1), ('WAIST', 2), ('HIP', 3), ('THIGH', 4), ('RISE', 5), ('HEM', 6)) AS i (item, sort_order)
WHERE s.category = 'BOTTOM';
