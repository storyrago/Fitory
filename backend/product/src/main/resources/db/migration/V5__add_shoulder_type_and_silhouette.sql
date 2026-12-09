-- 2-A 사이즈 추천에 쓰는 상품 항목. 어깨 구조는 상의·아우터만, 실루엣은 바지만 가진다
ALTER TABLE products
    ADD COLUMN shoulder_type varchar(10) CHECK (shoulder_type IN ('NORMAL', 'DROP')),
    ADD COLUMN silhouette    varchar(10) CHECK (silhouette IN ('STRAIGHT', 'TAPERED', 'BOOTCUT', 'BALLOON', 'JOGGER'));

-- 이미 있는 상품은 기본값으로 채운다. 새로 만드는 시드 상품은 생성기가 규칙대로 정한다
UPDATE products SET shoulder_type = 'NORMAL' WHERE category IN ('TOP', 'OUTER');
UPDATE products SET silhouette = 'STRAIGHT' WHERE category = 'BOTTOM';

-- 대상 카테고리면 반드시 값이 있고, 대상이 아니면 반드시 NULL이다
ALTER TABLE products
    ADD CONSTRAINT products_shoulder_type_category_check
        CHECK ((category IN ('TOP', 'OUTER')) = (shoulder_type IS NOT NULL)),
    ADD CONSTRAINT products_silhouette_category_check
        CHECK ((category = 'BOTTOM') = (silhouette IS NOT NULL));
