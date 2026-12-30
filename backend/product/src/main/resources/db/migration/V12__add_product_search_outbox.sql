-- 검색 색인(OpenSearch)에 반영할 상품 번호. 검색에 쓰는 값이 바뀌면 트리거가 같은 트랜잭션에서 넣고,
-- 색인 작업이 그 상품의 지금 값을 읽어 덮어쓴 뒤 줄을 지운다.
-- 같은 상품의 줄이 이미 있어도 또 넣는다. 넣지 않으면 색인하는 사이에 생긴 변경을 놓칠 수 있다.
-- 지운 상품의 번호도 남아야 하므로 products 외래 키를 두지 않는다
CREATE TABLE product_search_outbox (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id bigint NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    -- OpenSearch가 거부한 상품만 값이 있다. 비어 있으면 처리할 줄이다
    failed_at  timestamptz,
    error      text
);

CREATE INDEX product_search_outbox_pending_idx ON product_search_outbox (created_at) WHERE failed_at IS NULL;

-- 30일 판매량에서 빠진 날을 어디까지 처리했는지(서울 날짜) 적는 한 줄.
-- 첫 값은 30일 전이다. 처음 한 번은 넉넉히 처리한다
CREATE TABLE product_search_sales_window (
    id             smallint PRIMARY KEY CHECK (id = 1),
    processed_date date NOT NULL
);

INSERT INTO product_search_sales_window (id, processed_date)
VALUES (1, (now() AT TIME ZONE 'Asia/Seoul')::date - 30);

CREATE FUNCTION products_search_outbox_trigger() RETURNS trigger AS $$
BEGIN
    INSERT INTO product_search_outbox (product_id)
    VALUES (CASE WHEN TG_OP = 'DELETE' THEN OLD.id ELSE NEW.id END);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER products_search_outbox
    AFTER INSERT OR DELETE ON products
    FOR EACH ROW EXECUTE FUNCTION products_search_outbox_trigger();

-- INSERT와 DELETE 트리거의 WHEN은 OLD와 NEW를 함께 볼 수 없어 UPDATE만 나눈다.
-- 판매가는 생성 열이라 정가와 할인율로 본다
CREATE TRIGGER products_search_outbox_update
    AFTER UPDATE ON products
    FOR EACH ROW
    WHEN (OLD.brand_id IS DISTINCT FROM NEW.brand_id
          OR OLD.category IS DISTINCT FROM NEW.category
          OR OLD.sub_type IS DISTINCT FROM NEW.sub_type
          OR OLD.fit IS DISTINCT FROM NEW.fit
          OR OLD.name IS DISTINCT FROM NEW.name
          OR OLD.thickness IS DISTINCT FROM NEW.thickness
          OR OLD.status IS DISTINCT FROM NEW.status
          OR OLD.list_price IS DISTINCT FROM NEW.list_price
          OR OLD.discount_rate IS DISTINCT FROM NEW.discount_rate
          OR OLD.wish_count IS DISTINCT FROM NEW.wish_count
          OR OLD.created_at IS DISTINCT FROM NEW.created_at)
    EXECUTE FUNCTION products_search_outbox_trigger();

-- product_id 열이 있는 표가 함께 쓴다. 줄이 다른 상품으로 옮겨 가면 두 상품을 모두 적는다
CREATE FUNCTION product_rows_search_outbox_trigger() RETURNS trigger AS $$
BEGIN
    IF TG_OP <> 'INSERT' THEN
        INSERT INTO product_search_outbox (product_id) VALUES (OLD.product_id);
    END IF;
    IF TG_OP = 'INSERT' OR (TG_OP = 'UPDATE' AND NEW.product_id <> OLD.product_id) THEN
        INSERT INTO product_search_outbox (product_id) VALUES (NEW.product_id);
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER product_materials_search_outbox
    AFTER INSERT OR UPDATE OR DELETE ON product_materials
    FOR EACH ROW EXECUTE FUNCTION product_rows_search_outbox_trigger();

CREATE TRIGGER product_seasons_search_outbox
    AFTER INSERT OR UPDATE OR DELETE ON product_seasons
    FOR EACH ROW EXECUTE FUNCTION product_rows_search_outbox_trigger();

CREATE TRIGGER product_review_stats_search_outbox
    AFTER INSERT OR UPDATE OR DELETE ON product_review_stats
    FOR EACH ROW EXECUTE FUNCTION product_rows_search_outbox_trigger();

CREATE FUNCTION variant_daily_sales_search_outbox_trigger() RETURNS trigger AS $$
BEGIN
    INSERT INTO product_search_outbox (product_id)
    SELECT DISTINCT v.product_id FROM product_variants v WHERE v.id IN (OLD.variant_id, NEW.variant_id);
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER variant_daily_sales_search_outbox
    AFTER INSERT OR UPDATE OR DELETE ON variant_daily_sales
    FOR EACH ROW EXECUTE FUNCTION variant_daily_sales_search_outbox_trigger();

CREATE FUNCTION brands_search_outbox_trigger() RETURNS trigger AS $$
BEGIN
    INSERT INTO product_search_outbox (product_id) SELECT p.id FROM products p WHERE p.brand_id = NEW.id;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER brands_search_outbox
    AFTER UPDATE OF name ON brands
    FOR EACH ROW
    WHEN (OLD.name IS DISTINCT FROM NEW.name)
    EXECUTE FUNCTION brands_search_outbox_trigger();
