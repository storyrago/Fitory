-- 시드 판매량과 가격 이력은 기준일(2026-12-12)까지만 있다. 덤프를 다시 만들기 전에 날짜를 :days일 뒤로 옮긴다.
-- 실행: docker compose exec -T postgres psql -U postgres -d product_db -v days=30 -f - < scripts/shift-product-dates.sql
-- 기본 키가 겹침을 바로 검사하므로 옮긴 행을 임시 테이블에 담았다가 지우고 다시 넣는다
-- 검색 아웃박스에는 남기지 않는다. 끝나면 POST /internal/search/reindex를 부른다
BEGIN;

-- 검색 아웃박스 트리거를 끈다. V12가 없는 DB에서는 아무것도 하지 않는다
DO $$
DECLARE t record;
BEGIN
    FOR t IN SELECT tgrelid::regclass AS tbl, tgname FROM pg_trigger
             WHERE NOT tgisinternal AND tgname LIKE '%\_search\_outbox%'
               AND tgrelid IN ('products'::regclass, 'variant_daily_sales'::regclass)
    LOOP
        EXECUTE format('ALTER TABLE %s DISABLE TRIGGER %I', t.tbl, t.tgname);
    END LOOP;
END
$$;

UPDATE products SET created_at = created_at + make_interval(days => :days);

CREATE TEMP TABLE shifted_sales ON COMMIT DROP AS
SELECT variant_id, sale_date + :days AS sale_date, quantity FROM variant_daily_sales;
DELETE FROM variant_daily_sales;
INSERT INTO variant_daily_sales (variant_id, sale_date, quantity) SELECT * FROM shifted_sales;

CREATE TEMP TABLE shifted_prices ON COMMIT DROP AS
SELECT product_id, list_price, discount_rate,
       tstzrange(lower(valid_period) + make_interval(days => :days),
                 upper(valid_period) + make_interval(days => :days), '[)') AS valid_period
FROM price_histories;
DELETE FROM price_histories;
INSERT INTO price_histories (product_id, list_price, discount_rate, valid_period) SELECT * FROM shifted_prices;

-- 검색 아웃박스 트리거를 다시 켠다
DO $$
DECLARE t record;
BEGIN
    FOR t IN SELECT tgrelid::regclass AS tbl, tgname FROM pg_trigger
             WHERE NOT tgisinternal AND tgname LIKE '%\_search\_outbox%'
               AND tgrelid IN ('products'::regclass, 'variant_daily_sales'::regclass)
    LOOP
        EXECUTE format('ALTER TABLE %s ENABLE TRIGGER %I', t.tbl, t.tgname);
    END LOOP;
END
$$;

COMMIT;
