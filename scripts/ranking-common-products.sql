-- 세부 유형마다 "흔한 상품"(판매량 순으로 더해 합의 50%를 채우는 상품까지, 설계서 5.3) 개수를 센다.
-- 실행: docker compose exec -T postgres psql -U postgres -d ranking_db < scripts/ranking-common-products.sql
-- 비율을 바꿔 보려면 아래 0.5를 바꾼다(ranking.picks.common-sales-share)
WITH ranked AS (
    SELECT sub_type,
           sales_30d,
           sum(sales_30d) OVER (PARTITION BY sub_type ORDER BY sales_30d DESC, product_id
                                ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS acc,
           sum(sales_30d) OVER (PARTITION BY sub_type) AS total
    FROM product_stats
)
SELECT sub_type                                                          AS 세부_유형,
       count(*)                                                          AS 상품_수,
       max(total)                                                        AS 판매량_합,
       -- 앞 상품까지의 합이 아직 절반이 안 되면 이 상품도 흔한 상품이다
       count(*) FILTER (WHERE total > 0 AND acc - sales_30d < 0.5 * total) AS 흔한_상품_수
FROM ranked
GROUP BY sub_type
ORDER BY sub_type;
