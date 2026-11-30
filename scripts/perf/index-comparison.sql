-- 상품 목록 조회의 실행 계획과 시간을 인덱스가 있을 때와 없을 때로 비교한다.
-- 인덱스 삭제는 트랜잭션 안에서 하고 ROLLBACK하므로 스키마는 바뀌지 않는다.
-- 아래 조회문은 JdbcProductQueryRepository.findPage와 count가 실행하는 SQL과 같다.
\pset pager off
ANALYZE;

\set list 'SELECT p.id, b.name AS brand_name, p.name, p.list_price, p.discount_rate, p.sale_price, (SELECT i.path FROM product_images i WHERE i.product_id = p.id AND i.type = ''MAIN'' ORDER BY i.sort_order LIMIT 1) AS main_image, NOT EXISTS (SELECT 1 FROM product_variants v JOIN stocks s ON s.variant_id = v.id WHERE v.product_id = p.id AND s.quantity > 0) AS sold_out FROM products p JOIN brands b ON b.id = p.brand_id WHERE p.category = ''TOP'' AND p.status = ''ON_SALE'''
\set count 'SELECT count(*) FROM products p WHERE p.category = ''TOP'' AND p.status = ''ON_SALE'''
\set drop_indexes 'DROP INDEX products_latest_idx, products_price_idx, products_discount_idx'

\echo '##### 1. 최신순 1페이지 / 인덱스 있음'
EXPLAIN (ANALYZE, BUFFERS) :list ORDER BY p.created_at DESC, p.id DESC LIMIT 20 OFFSET 0;
\echo '##### 1. 최신순 1페이지 / 인덱스 없음'
BEGIN;
:drop_indexes;
EXPLAIN (ANALYZE, BUFFERS) :list ORDER BY p.created_at DESC, p.id DESC LIMIT 20 OFFSET 0;
ROLLBACK;

\echo '##### 2. 낮은 가격순 1페이지 / 인덱스 있음'
EXPLAIN (ANALYZE, BUFFERS) :list ORDER BY p.sale_price ASC, p.id ASC LIMIT 20 OFFSET 0;
\echo '##### 2. 낮은 가격순 1페이지 / 인덱스 없음'
BEGIN;
:drop_indexes;
EXPLAIN (ANALYZE, BUFFERS) :list ORDER BY p.sale_price ASC, p.id ASC LIMIT 20 OFFSET 0;
ROLLBACK;

\echo '##### 3. 할인율순 1페이지 / 인덱스 있음'
EXPLAIN (ANALYZE, BUFFERS) :list ORDER BY p.discount_rate DESC, p.id DESC LIMIT 20 OFFSET 0;
\echo '##### 3. 할인율순 1페이지 / 인덱스 없음'
BEGIN;
:drop_indexes;
EXPLAIN (ANALYZE, BUFFERS) :list ORDER BY p.discount_rate DESC, p.id DESC LIMIT 20 OFFSET 0;
ROLLBACK;

\echo '##### 4. 최신순 1500페이지 / 인덱스 있음'
EXPLAIN (ANALYZE, BUFFERS) :list ORDER BY p.created_at DESC, p.id DESC LIMIT 20 OFFSET 29980;
\echo '##### 4. 최신순 1500페이지 / 인덱스 없음'
BEGIN;
:drop_indexes;
EXPLAIN (ANALYZE, BUFFERS) :list ORDER BY p.created_at DESC, p.id DESC LIMIT 20 OFFSET 29980;
ROLLBACK;

\echo '##### 5. 전체 상품 수 / 인덱스 있음'
EXPLAIN (ANALYZE, BUFFERS) :count;
\echo '##### 5. 전체 상품 수 / 인덱스 없음'
BEGIN;
:drop_indexes;
EXPLAIN (ANALYZE, BUFFERS) :count;
ROLLBACK;

-- 아래는 개선안 실험이다. 한 페이지에 들어갈 상품 20개를 먼저 고른 뒤에 대표 이미지와 품절 여부를 계산한다.
\set page_first 'SELECT p.id, b.name AS brand_name, p.name, p.list_price, p.discount_rate, p.sale_price, (SELECT i.path FROM product_images i WHERE i.product_id = p.id AND i.type = ''MAIN'' ORDER BY i.sort_order LIMIT 1) AS main_image, NOT EXISTS (SELECT 1 FROM product_variants v JOIN stocks s ON s.variant_id = v.id WHERE v.product_id = p.id AND s.quantity > 0) AS sold_out FROM (SELECT * FROM products WHERE category = ''TOP'' AND status = ''ON_SALE'' ORDER BY created_at DESC, id DESC LIMIT 20 OFFSET'
\set page_rest ') p JOIN brands b ON b.id = p.brand_id ORDER BY p.created_at DESC, p.id DESC'

\echo '##### 6. 개선안: 최신순 1페이지 / 인덱스 있음'
EXPLAIN (ANALYZE, BUFFERS) :page_first 0 :page_rest;
\echo '##### 6. 개선안: 최신순 1페이지 / 인덱스 없음'
BEGIN;
:drop_indexes;
EXPLAIN (ANALYZE, BUFFERS) :page_first 0 :page_rest;
ROLLBACK;

\echo '##### 7. 개선안: 최신순 1500페이지 / 인덱스 있음'
EXPLAIN (ANALYZE, BUFFERS) :page_first 29980 :page_rest;
\echo '##### 7. 개선안: 최신순 1500페이지 / 인덱스 없음'
BEGIN;
:drop_indexes;
EXPLAIN (ANALYZE, BUFFERS) :page_first 29980 :page_rest;
ROLLBACK;
