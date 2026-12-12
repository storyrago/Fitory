-- 3-B 소재 정보, 가격 이력, 판매량

-- 기간 겹침을 막는 기본 키(WITHOUT OVERLAPS)가 bigint를 GiST 인덱스에 넣으려면 필요하다.
-- 신뢰된 확장이라 DB 소유자(product_user)가 만들 수 있다
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- 소재 정보. 이미 있는 상품에는 값이 없고 시드가 채운다. 값이 없으면 화면이 그 줄을 뺀다
ALTER TABLE products
    ADD COLUMN thickness  varchar(10) CHECK (thickness IN ('THIN', 'MEDIUM', 'THICK')),
    ADD COLUMN sheerness  varchar(10) CHECK (sheerness IN ('NONE', 'SLIGHT', 'SHEER')),
    ADD COLUMN stretch    varchar(10) CHECK (stretch IN ('NONE', 'SLIGHT', 'GOOD')),
    ADD COLUMN has_lining boolean,
    -- 안감은 아우터만 값이 있다
    ADD CONSTRAINT products_has_lining_category_check CHECK (category = 'OUTER' OR has_lining IS NULL);

-- 혼용률. 합이 100인지는 애플리케이션이 검사한다
CREATE TABLE product_materials (
    product_id bigint NOT NULL REFERENCES products (id),
    fiber      varchar(20) NOT NULL CHECK (fiber IN ('COTTON', 'POLYESTER', 'NYLON', 'WOOL', 'ACRYLIC', 'RAYON',
                                                     'LINEN', 'POLYURETHANE', 'CASHMERE', 'MODAL')),
    percent    int NOT NULL CHECK (percent BETWEEN 1 AND 100),
    PRIMARY KEY (product_id, fiber)
);

-- 상품의 계절. 하나 이상인지는 애플리케이션이 검사한다
CREATE TABLE product_seasons (
    product_id bigint NOT NULL REFERENCES products (id),
    season     varchar(10) NOT NULL CHECK (season IN ('SPRING', 'SUMMER', 'FALL', 'WINTER')),
    PRIMARY KEY (product_id, season)
);

-- 가격 이력. 한 줄이 한 가격의 유효 기간이다([시작, 끝)). 끝이 비어 있으면 지금 가격이다.
-- 같은 상품의 기간이 겹치면 기본 키가 거부하므로 열린 줄은 상품마다 하나뿐이다
CREATE TABLE price_histories (
    product_id    bigint NOT NULL REFERENCES products (id),
    list_price    int NOT NULL CHECK (list_price > 0),
    discount_rate int NOT NULL CHECK (discount_rate BETWEEN 0 AND 99),
    valid_period  tstzrange NOT NULL,
    PRIMARY KEY (product_id, valid_period WITHOUT OVERLAPS)
);

-- 사이즈 옵션의 날짜별 판매 수량. 날짜는 서울 시간이다
CREATE TABLE variant_daily_sales (
    variant_id bigint NOT NULL REFERENCES product_variants (id),
    sale_date  date NOT NULL,
    quantity   int NOT NULL CHECK (quantity >= 0),
    PRIMARY KEY (variant_id, sale_date)
);

-- 정가나 할인율이 실제로 바뀌면 열린 줄을 지금 시각으로 닫고 새 줄을 연다.
-- 같은 트랜잭션에서 두 번 바뀌면 now()가 같아 닫은 줄이 빈 기간이 되므로, 지금 시작한 열린 줄은 닫지 않고 지운다.
-- 첫 줄은 상품을 만드는 쪽(시드)이 쓴다. 열린 줄이 없으면 새 줄만 연다
CREATE FUNCTION record_price_history() RETURNS trigger AS $$
BEGIN
    IF NEW.list_price = OLD.list_price AND NEW.discount_rate = OLD.discount_rate THEN
        RETURN NULL;
    END IF;
    DELETE FROM price_histories
    WHERE product_id = NEW.id AND upper_inf(valid_period) AND lower(valid_period) >= now();
    UPDATE price_histories
    SET valid_period = tstzrange(lower(valid_period), now(), '[)')
    WHERE product_id = NEW.id AND upper_inf(valid_period);
    INSERT INTO price_histories (product_id, list_price, discount_rate, valid_period)
    VALUES (NEW.id, NEW.list_price, NEW.discount_rate, tstzrange(now(), NULL, '[)'));
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER products_price_history
    AFTER UPDATE OF list_price, discount_rate ON products
    FOR EACH ROW EXECUTE FUNCTION record_price_history();
