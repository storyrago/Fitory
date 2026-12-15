-- 5-A 검색. 상품마다 검색용 문서(tsvector) 한 줄을 트리거가 만들고, 목록 API가 @@와 ts_rank로 거르고 정렬한다.
-- 'simple' 설정은 형태소를 나누지 않고 띄어쓰기와 기호에서만 나누며 소문자로 바꾼다

-- 속성 코드의 검색어. 화면에 쓰는 이름과 동의어를 함께 둔다. 문서의 가중치 B 부분이 된다.
-- 핏은 상의·아우터(FIT_UPPER)와 하의(FIT_BOTTOM)의 화면 이름이 달라 나눈다
CREATE TABLE search_words (
    code_type varchar(20) NOT NULL CHECK (code_type IN ('SUB_TYPE', 'FIT_UPPER', 'FIT_BOTTOM', 'FIBER', 'SEASON', 'THICKNESS')),
    code      varchar(30) NOT NULL,
    word      varchar(30) NOT NULL,
    PRIMARY KEY (code_type, code, word)
);

INSERT INTO search_words (code_type, code, word) VALUES
    ('SUB_TYPE', 'SHORT_SLEEVE_TEE', '반팔티'), ('SUB_TYPE', 'SHORT_SLEEVE_TEE', '반팔'),
    ('SUB_TYPE', 'SHORT_SLEEVE_TEE', '반소매'), ('SUB_TYPE', 'SHORT_SLEEVE_TEE', '티셔츠'),
    ('SUB_TYPE', 'LONG_SLEEVE_TEE', '긴팔티'), ('SUB_TYPE', 'LONG_SLEEVE_TEE', '긴팔'),
    ('SUB_TYPE', 'LONG_SLEEVE_TEE', '긴소매'), ('SUB_TYPE', 'LONG_SLEEVE_TEE', '롱슬리브'),
    ('SUB_TYPE', 'LONG_SLEEVE_TEE', '티셔츠'),
    ('SUB_TYPE', 'SHIRT', '셔츠'), ('SUB_TYPE', 'SHIRT', '남방'),
    ('SUB_TYPE', 'SWEATSHIRT', '맨투맨'), ('SUB_TYPE', 'SWEATSHIRT', '스웨트셔츠'),
    ('SUB_TYPE', 'HOODIE', '후드'), ('SUB_TYPE', 'HOODIE', '후디'), ('SUB_TYPE', 'HOODIE', '후드티'),
    ('SUB_TYPE', 'KNIT', '니트'), ('SUB_TYPE', 'KNIT', '스웨터'),
    ('SUB_TYPE', 'JACKET', '자켓'), ('SUB_TYPE', 'JACKET', '재킷'),
    ('SUB_TYPE', 'COAT', '코트'),
    ('SUB_TYPE', 'PADDING', '패딩'), ('SUB_TYPE', 'PADDING', '다운'),
    ('SUB_TYPE', 'JUMPER', '점퍼'), ('SUB_TYPE', 'JUMPER', '잠바'), ('SUB_TYPE', 'JUMPER', '블루종'),
    ('SUB_TYPE', 'CARDIGAN', '가디건'), ('SUB_TYPE', 'CARDIGAN', '카디건'),
    ('SUB_TYPE', 'VEST', '베스트'), ('SUB_TYPE', 'VEST', '조끼'),
    ('SUB_TYPE', 'DENIM', '데님'), ('SUB_TYPE', 'DENIM', '청바지'), ('SUB_TYPE', 'DENIM', '진'),
    ('SUB_TYPE', 'SLACKS', '슬랙스'),
    ('SUB_TYPE', 'COTTON_PANTS', '면바지'), ('SUB_TYPE', 'COTTON_PANTS', '치노'),
    ('SUB_TYPE', 'TRAINING_PANTS', '트레이닝'), ('SUB_TYPE', 'TRAINING_PANTS', '츄리닝'),
    ('SUB_TYPE', 'TRAINING_PANTS', '조거'),
    ('SUB_TYPE', 'SHORTS', '반바지'), ('SUB_TYPE', 'SHORTS', '숏팬츠'),
    ('FIT_UPPER', 'SLIM', '슬림'), ('FIT_UPPER', 'REGULAR', '레귤러'),
    ('FIT_UPPER', 'SEMI_OVER', '세미오버'), ('FIT_UPPER', 'OVER', '오버'), ('FIT_UPPER', 'OVER', '오버핏'),
    ('FIT_BOTTOM', 'SLIM', '슬림'), ('FIT_BOTTOM', 'REGULAR', '레귤러'), ('FIT_BOTTOM', 'REGULAR', '스트레이트'),
    ('FIT_BOTTOM', 'SEMI_OVER', '세미와이드'), ('FIT_BOTTOM', 'OVER', '와이드'),
    ('FIBER', 'COTTON', '면'), ('FIBER', 'COTTON', '코튼'),
    ('FIBER', 'POLYESTER', '폴리에스터'), ('FIBER', 'NYLON', '나일론'),
    ('FIBER', 'WOOL', '울'), ('FIBER', 'WOOL', '양모'), ('FIBER', 'ACRYLIC', '아크릴'),
    ('FIBER', 'RAYON', '레이온'), ('FIBER', 'LINEN', '린넨'), ('FIBER', 'LINEN', '리넨'),
    ('FIBER', 'POLYURETHANE', '폴리우레탄'), ('FIBER', 'POLYURETHANE', '스판'),
    ('FIBER', 'CASHMERE', '캐시미어'), ('FIBER', 'MODAL', '모달'),
    ('SEASON', 'SPRING', '봄'), ('SEASON', 'SUMMER', '여름'), ('SEASON', 'FALL', '가을'), ('SEASON', 'WINTER', '겨울'),
    ('THICKNESS', 'THIN', '얇은'), ('THICKNESS', 'THIN', '얇음'), ('THICKNESS', 'MEDIUM', '보통'),
    ('THICKNESS', 'THICK', '두꺼운'), ('THICKNESS', 'THICK', '두꺼움'), ('THICKNESS', 'THICK', '두툼');

CREATE TABLE product_search (
    product_id bigint PRIMARY KEY REFERENCES products (id),
    document   tsvector NOT NULL
);

CREATE INDEX product_search_document_idx ON product_search USING GIN (document);

-- 상품 하나의 문서를 다시 만든다. 상품명·브랜드명은 가중치 A, 속성 검색어는 B다
CREATE FUNCTION refresh_product_search(target bigint) RETURNS void AS $$
    INSERT INTO product_search (product_id, document)
    SELECT p.id,
           setweight(to_tsvector('simple', p.name || ' ' || b.name), 'A')
           || setweight(to_tsvector('simple', coalesce((
                  SELECT string_agg(w.word, ' ')
                  FROM search_words w
                  WHERE (w.code_type = 'SUB_TYPE' AND w.code = p.sub_type)
                     OR (w.code_type = CASE WHEN p.category = 'BOTTOM' THEN 'FIT_BOTTOM' ELSE 'FIT_UPPER' END
                         AND w.code = p.fit)
                     OR (w.code_type = 'THICKNESS' AND w.code = p.thickness)
                     OR (w.code_type = 'FIBER'
                         AND w.code IN (SELECT m.fiber FROM product_materials m WHERE m.product_id = p.id))
                     OR (w.code_type = 'SEASON'
                         AND w.code IN (SELECT s.season FROM product_seasons s WHERE s.product_id = p.id))), '')), 'B')
    FROM products p
    JOIN brands b ON b.id = p.brand_id
    WHERE p.id = target
    ON CONFLICT (product_id) DO UPDATE SET document = EXCLUDED.document;
$$ LANGUAGE sql;

CREATE FUNCTION products_search_trigger() RETURNS trigger AS $$
BEGIN
    PERFORM refresh_product_search(NEW.id);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

-- 문서에 들어가는 열이 바뀔 때만 다시 만든다. 찜 수나 가격이 바뀔 때는 돌지 않는다
CREATE TRIGGER products_search
    AFTER INSERT OR UPDATE OF brand_id, category, sub_type, fit, name, thickness ON products
    FOR EACH ROW EXECUTE FUNCTION products_search_trigger();

CREATE FUNCTION product_attributes_search_trigger() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        PERFORM refresh_product_search(OLD.product_id);
    ELSE
        PERFORM refresh_product_search(NEW.product_id);
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER product_materials_search
    AFTER INSERT OR UPDATE OR DELETE ON product_materials
    FOR EACH ROW EXECUTE FUNCTION product_attributes_search_trigger();

CREATE TRIGGER product_seasons_search
    AFTER INSERT OR UPDATE OR DELETE ON product_seasons
    FOR EACH ROW EXECUTE FUNCTION product_attributes_search_trigger();

CREATE FUNCTION brands_search_trigger() RETURNS trigger AS $$
BEGIN
    PERFORM refresh_product_search(p.id) FROM products p WHERE p.brand_id = NEW.id;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER brands_search
    AFTER UPDATE OF name ON brands
    FOR EACH ROW EXECUTE FUNCTION brands_search_trigger();

-- 이미 있는 상품의 문서를 만든다
SELECT refresh_product_search(id) FROM products;
