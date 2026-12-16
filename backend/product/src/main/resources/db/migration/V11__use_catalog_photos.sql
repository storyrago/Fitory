-- 상품 이미지를 이름만 적힌 자리표시 SVG에서 AI로 만든 상품 사진(data/images/catalog)으로 바꾼다.
-- 세부 유형마다 색 4가지 사진이 있고, 상품은 (id % 4 + 1)번 색을 쓴다. 상세 이미지는 보조 사진을 같이 쓴다.
UPDATE product_images pi
SET path = '/images/catalog/' || replace(lower(p.sub_type), '_', '-') || '-' || (p.id % 4 + 1)
           || CASE pi.type WHEN 'MAIN' THEN '-main' ELSE '-sub' END || '.webp'
FROM products p
WHERE p.id = pi.product_id
  AND pi.path LIKE '/images/products/%';
