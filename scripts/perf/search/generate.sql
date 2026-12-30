-- 단어를 조합해 측정용 상품을 :target개로 채우고 검색 문서를 한 번에 다시 만든다.
-- 실행: restore.sh → vocab.sql → psql -v target=100000 -f - < generate.sql
-- 규칙은 docs/superpowers/specs/2026-12-28-search-engine-comparison-design.md 5.1장.
-- random()을 쓰지 않고 상품 번호의 해시로만 고른다. 다시 만들어도 같은 상품이 나온다.
\set ON_ERROR_STOP on
\timing on
\pset pager off

-- 고르는 일마다 다른 소금값. 값이 커서 다른 상품 번호의 해시와 겹치지 않는다.
\set s_sub        1000000007
\set s_template   2000000011
\set s_brand      3000000019
\set s_mod_count  4000000007
\set s_mod1       5000000029
\set s_mod2       6000000001
\set s_fiber_on   7000000001
\set s_fiber_word 8000000011
\set s_joined     9000000001
\set s_color_on   10000000019
\set s_color      11000000003
\set s_mat_count  12000000017
\set s_mat1       13000000003
\set s_mat2       14000000029
\set s_mat_pct    15000000023
\set s_season_n   16000000033
\set s_season_at  17000000011
\set s_created    18000000041

\echo == 1. 원본 검색 문서를 비교용으로 남긴다
-- 이 표가 이미 있으면 여기서 멈춘다. 앞 규모 위에 덧붙이지 않도록 restore.sh부터 다시 실행한다.
CREATE TABLE perf_original_search AS SELECT * FROM product_search;

\echo == 2. 검색 문서와 검색 아웃박스 트리거를 끈다
ALTER TABLE products DISABLE TRIGGER products_search;
ALTER TABLE product_materials DISABLE TRIGGER product_materials_search;
ALTER TABLE product_seasons DISABLE TRIGGER product_seasons_search;
-- 검색 아웃박스 트리거는 V12부터 있다. V12가 없는 덤프에서 되살린 DB에서는 아무것도 하지 않는다.
DO $$
DECLARE t record;
BEGIN
    FOR t IN SELECT tgrelid::regclass AS tbl, tgname FROM pg_trigger
             WHERE NOT tgisinternal AND tgname LIKE '%\_search\_outbox%'
               AND tgrelid IN ('products'::regclass, 'product_materials'::regclass, 'product_seasons'::regclass)
    LOOP
        EXECUTE format('ALTER TABLE %s DISABLE TRIGGER %I', t.tbl, t.tgname);
    END LOOP;
END
$$;

\echo == 3. 브랜드를 500개로 채운다
-- 이름 = 앞말 + ' ' + 뒷말. 이미 있는 이름은 빼고, 해시 순으로 섞어 번호를 붙인다.
INSERT INTO brands (id, name, description, logo_image)
SELECT (SELECT max(id) FROM brands) + row_number() OVER (ORDER BY hashtextextended(c.name, 0), c.name COLLATE "C"),
       c.name,
       '측정용 가상 브랜드입니다.',
       '/images/brands/perf.svg'
FROM (SELECT h.word || ' ' || t.word AS name FROM perf_brand_heads h CROSS JOIN perf_brand_tails t) c
WHERE c.name NOT IN (SELECT name FROM brands)
ORDER BY hashtextextended(c.name, 0), c.name COLLATE "C"
LIMIT 500 - (SELECT count(*) FROM brands);

DO $$
BEGIN
    IF (SELECT count(*) FROM brands) <> 500 THEN
        RAISE EXCEPTION '브랜드가 500개가 아니다: %', (SELECT count(*) FROM brands);
    END IF;
    -- 아래 INSERT가 열 이름을 적어 두었다. 열이 늘면 틀에서 가져올 열을 빠뜨리게 되므로 멈춘다.
    IF (SELECT count(*) FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'products') <> 19 THEN
        RAISE EXCEPTION 'products의 열 수가 달라졌다. generate.sql의 열 목록을 고친다';
    END IF;
END
$$;

\echo == 4. 상품마다 고른 값을 임시 표에 만든다
-- 상품 번호와 소금값의 해시. h는 0 이상 2^32 미만의 정수, u는 0 이상 1 미만의 실수다.
CREATE FUNCTION pg_temp.h(id bigint, salt bigint) RETURNS bigint
    LANGUAGE sql IMMUTABLE AS 'SELECT hashint8(id # salt)::bigint + 2147483648';
CREATE FUNCTION pg_temp.u(id bigint, salt bigint) RETURNS float8
    LANGUAGE sql IMMUTABLE AS 'SELECT (hashint8(id # salt)::bigint + 2147483648) / 4294967296::float8';

-- 가중치 1 ÷ 순위로 고르기: 순위별 누적 가중치의 시작점을 배열(lows)로 두고
-- width_bucket(u, lows)로 u가 들어가는 칸의 순위를 찾는다.
CREATE TEMP TABLE perf_gen AS
WITH
src AS MATERIALIZED (
    SELECT max(id) AS max_id, count(*) AS cnt FROM products
),
ids AS (
    SELECT g AS id FROM src, generate_series(src.max_id + 1, src.max_id + (:target - src.cnt)) g
),
-- 원본에 있는 세부 유형과, 세부 유형별 틀(원본 상품) 번호
sub AS MATERIALIZED (
    SELECT p.sub_type, s.name AS sub_name, count(*) AS tpl_count,
           row_number() OVER (ORDER BY p.sub_type COLLATE "C") - 1 AS sub_idx,
           count(*) OVER () AS sub_total
    FROM products p JOIN sub_types s ON s.code = p.sub_type
    GROUP BY p.sub_type, s.name
),
tpl AS MATERIALIZED (
    SELECT id AS tpl_id, sub_type, row_number() OVER (PARTITION BY sub_type ORDER BY id) - 1 AS tpl_idx
    FROM products
),
bw AS MATERIALIZED (
    SELECT array_agg(id ORDER BY rk) AS ids, array_agg(lo ORDER BY rk) AS lows
    FROM (SELECT id, rk, (sum(1 / rk::float8) OVER (ORDER BY rk) - 1 / rk::float8) / sum(1 / rk::float8) OVER () AS lo
          FROM (SELECT id, row_number() OVER (ORDER BY id) AS rk FROM brands) b) t
),
mw AS MATERIALIZED (
    SELECT array_agg(word ORDER BY rank) AS words, array_agg(lo ORDER BY rank) AS lows, count(*) AS total
    FROM (SELECT word, rank, (sum(1 / rank::float8) OVER (ORDER BY rank) - 1 / rank::float8) / sum(1 / rank::float8) OVER () AS lo
          FROM perf_modifiers) t
),
cw AS MATERIALIZED (
    SELECT array_agg(word ORDER BY rank) AS words, array_agg(lo ORDER BY rank) AS lows
    FROM (SELECT word, rank, (sum(1 / rank::float8) OVER (ORDER BY rank) - 1 / rank::float8) / sum(1 / rank::float8) OVER () AS lo
          FROM perf_colors) t
),
-- 상품명에 붙일 소재 단어(search_words의 FIBER 14개)와 그 소재 코드
fw AS MATERIALIZED (
    SELECT array_agg(word::text ORDER BY code COLLATE "C", word COLLATE "C") AS words,
           array_agg(code::text ORDER BY code COLLATE "C", word COLLATE "C") AS codes,
           count(*) AS total
    FROM search_words WHERE code_type = 'FIBER'
),
-- 소재 코드 10개
fc AS MATERIALIZED (
    SELECT array_agg(code::text ORDER BY code COLLATE "C") AS codes, count(*) AS total
    FROM (SELECT DISTINCT code FROM search_words WHERE code_type = 'FIBER') t
),
pick AS (
    SELECT i.id,
           pg_temp.h(i.id, :s_sub) % (SELECT sub_total FROM sub LIMIT 1) AS sub_idx,
           pg_temp.h(i.id, :s_template) AS tpl_hash,
           bw.ids[width_bucket(pg_temp.u(i.id, :s_brand), bw.lows)] AS brand_id,
           -- 수식어 개수: 0개 20%, 1개 50%, 2개 30%
           CASE WHEN pg_temp.u(i.id, :s_mod_count) < 0.2 THEN 0
                WHEN pg_temp.u(i.id, :s_mod_count) < 0.7 THEN 1
                ELSE 2 END AS mod_count,
           width_bucket(pg_temp.u(i.id, :s_mod1), mw.lows) AS mod1,
           width_bucket(pg_temp.u(i.id, :s_mod2), mw.lows) AS mod2_raw,
           mw.total AS mod_total,
           pg_temp.u(i.id, :s_fiber_on) < 0.5 AS has_fiber_word,
           1 + (pg_temp.h(i.id, :s_fiber_word) % fw.total)::int AS fiber_word_idx,
           pg_temp.u(i.id, :s_joined) < 0.3 AS joined_pick,
           pg_temp.u(i.id, :s_color_on) < 0.5 AS has_color,
           width_bucket(pg_temp.u(i.id, :s_color), cw.lows) AS color_idx,
           -- 소재 단어가 없을 때: 소재 1가지 또는 서로 다른 2가지
           pg_temp.h(i.id, :s_mat_count) % 2 = 0 AS one_material,
           (pg_temp.h(i.id, :s_mat1) % fc.total)::int AS mat1_idx,
           (pg_temp.h(i.id, :s_mat2) % (fc.total - 1))::int AS mat2_step,
           fc.total::int AS mat_total,
           50 + 5 * (pg_temp.h(i.id, :s_mat_pct) % 10)::int AS mat1_percent,
           1 + (pg_temp.h(i.id, :s_season_n) % 3)::int AS season_count,
           (pg_temp.h(i.id, :s_season_at) % 4)::int AS season_start,
           (pg_temp.h(i.id, :s_created) % (1095 * 86400 + 1))::int AS age_seconds
    FROM ids i, bw, mw, cw, fw, fc
)
SELECT k.id,
       k.brand_id,
       t.tpl_id,
       concat_ws(' ',
           CASE WHEN k.mod_count >= 1 THEN mw.words[k.mod1] END,
           -- 두 번째 수식어가 첫 번째와 같으면 다음 순위 단어로 바꾼다
           CASE WHEN k.mod_count = 2
                THEN mw.words[CASE WHEN k.mod2_raw = k.mod1 THEN k.mod1 % k.mod_total + 1 ELSE k.mod2_raw END] END,
           CASE WHEN k.has_fiber_word
                THEN fw.words[k.fiber_word_idx] || CASE WHEN k.joined_pick THEN '' ELSE ' ' END
                ELSE '' END || s.sub_name,
           CASE WHEN k.has_color THEN cw.words[k.color_idx] END) AS name,
       k.has_fiber_word AND k.joined_pick AS joined,
       CASE WHEN k.has_fiber_word THEN fw.codes[k.fiber_word_idx] ELSE fc.codes[1 + k.mat1_idx] END AS fiber1,
       CASE WHEN k.has_fiber_word OR k.one_material THEN 100 ELSE k.mat1_percent END AS fiber1_percent,
       CASE WHEN NOT k.has_fiber_word AND NOT k.one_material
            THEN fc.codes[1 + (k.mat1_idx + 1 + k.mat2_step) % k.mat_total] END AS fiber2,
       k.season_count,
       k.season_start,
       k.age_seconds
FROM pick k
JOIN sub s ON s.sub_idx = k.sub_idx
JOIN tpl t ON t.sub_type = s.sub_type AND t.tpl_idx = k.tpl_hash % s.tpl_count
CROSS JOIN mw CROSS JOIN cw CROSS JOIN fw CROSS JOIN fc;

\echo == 5. 상품, 소재, 계절을 넣는다
-- 핏, 두께, 판매 상태와 검색에 안 쓰이는 열은 틀(같은 세부 유형의 원본 상품)에서 가져온다.
-- sale_price는 생성 열이라 뺀다. wish_count는 0, created_at은 지금에서 0~1,095일 전.
INSERT INTO products (id, brand_id, category, sub_type, fit, name, description, list_price, discount_rate, status,
                      created_at, shoulder_type, silhouette, thickness, sheerness, stretch, has_lining, wish_count)
SELECT g.id, g.brand_id, t.category, t.sub_type, t.fit, g.name, t.description, t.list_price, t.discount_rate, t.status,
       now() - make_interval(secs => g.age_seconds),
       t.shoulder_type, t.silhouette, t.thickness, t.sheerness, t.stretch, t.has_lining, 0
FROM perf_gen g JOIN products t ON t.id = g.tpl_id
ORDER BY g.id;

INSERT INTO product_materials (product_id, fiber, percent)
SELECT id, fiber1, fiber1_percent FROM perf_gen
UNION ALL
SELECT id, fiber2, 100 - fiber1_percent FROM perf_gen WHERE fiber2 IS NOT NULL
ORDER BY 1, 2;

-- 계절 1~3개. 시작 계절에서 이어지는 계절을 넣는다.
INSERT INTO product_seasons (product_id, season)
SELECT g.id, (ARRAY['SPRING', 'SUMMER', 'FALL', 'WINTER'])[1 + (g.season_start + k) % 4]
FROM perf_gen g CROSS JOIN generate_series(0, 2) k
WHERE k < g.season_count
ORDER BY 1, 2;

\echo == 6. 검색 문서를 비우고 인덱스를 지운다
TRUNCATE product_search;
DROP INDEX product_search_document_idx;

\echo == 7. 검색 문서를 한 문장으로 채운다
-- V7__add_product_search.sql의 refresh_product_search에서 WHERE p.id = target과 ON CONFLICT만 뺀 식이다.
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
JOIN brands b ON b.id = p.brand_id;

\echo == 8. GIN 인덱스를 만든다
CREATE INDEX product_search_document_idx ON product_search USING GIN (document);

\echo == 9. 트리거를 다시 켜고 식별 열 순번을 맞춘다
ALTER TABLE products ENABLE TRIGGER products_search;
ALTER TABLE product_materials ENABLE TRIGGER product_materials_search;
ALTER TABLE product_seasons ENABLE TRIGGER product_seasons_search;
-- 아웃박스에 남지 않았으므로 OpenSearch 색인은 전체 재색인으로 맞춘다.
DO $$
DECLARE t record;
BEGIN
    FOR t IN SELECT tgrelid::regclass AS tbl, tgname FROM pg_trigger
             WHERE NOT tgisinternal AND tgname LIKE '%\_search\_outbox%'
               AND tgrelid IN ('products'::regclass, 'product_materials'::regclass, 'product_seasons'::regclass)
    LOOP
        EXECUTE format('ALTER TABLE %s ENABLE TRIGGER %I', t.tbl, t.tgname);
    END LOOP;
END
$$;

\pset tuples_only on
\pset format unaligned
SELECT 'products_id_seq ' || setval(pg_get_serial_sequence('products', 'id'), (SELECT max(id) FROM products));
SELECT 'brands_id_seq ' || setval(pg_get_serial_sequence('brands', 'id'), (SELECT max(id) FROM brands));

\echo == 10. VACUUM ANALYZE
VACUUM ANALYZE;

\echo == 11. 확인
SELECT 'brands ' || count(*) FROM brands;
SELECT 'products ' || count(*) FROM products;
SELECT 'on_sale ' || count(*) FROM products WHERE status = 'ON_SALE';
SELECT 'product_search ' || count(*) FROM product_search;
-- 원본 600개 가운데 한 번에 만든 문서가 트리거가 만든 문서와 다른 행의 수. 0이어야 한다.
SELECT 'search_mismatch ' || count(*)
FROM perf_original_search o LEFT JOIN product_search s ON s.product_id = o.product_id
WHERE s.document IS DISTINCT FROM o.document;
SELECT 'distinct_names ' || count(*) FROM (SELECT DISTINCT brand_id, name FROM products) t;
-- 붙여 쓴 상품명: 소재 단어 바로 뒤에 세부 유형 이름이 공백 없이 온다. 상품명에서 직접 센다.
SELECT 'joined_names ' || count(*)
FROM products p JOIN sub_types s ON s.code = p.sub_type
WHERE EXISTS (SELECT 1 FROM search_words w
              WHERE w.code_type = 'FIBER' AND position(' ' || w.word || s.name IN ' ' || p.name) > 0);
SELECT 'words ' || count(*) FROM ts_stat('SELECT document FROM product_search');
SELECT 'checksum ' || md5(string_agg(brand_id || ':' || name, ',' ORDER BY id)) FROM products;

\echo == 12. 크기(바이트)
SELECT 'product_search_total_bytes ' || pg_total_relation_size('product_search');
SELECT 'product_search_document_idx_bytes ' || pg_relation_size('product_search_document_idx');
