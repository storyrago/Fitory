package com.fitory.product.search;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.SalesWindow;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** 상품을 색인 문서로 바꾼다. 색인 작업과 전체 재색인이 같은 SQL을 쓴다. 판매 중지 상품도 읽고, 거르기는 검색이 한다. */
@Component
class ProductDocumentReader {

    /** words의 조건은 V7의 refresh_product_search와 같다. 뒤에 WHERE부터 붙인다. */
    private static final String SELECT = """
            SELECT p.id, p.name || ' ' || b.name AS name_brand,
                   coalesce((
                       SELECT string_agg(w.word, ' ')
                       FROM search_words w
                       WHERE (w.code_type = 'SUB_TYPE' AND w.code = p.sub_type)
                          OR (w.code_type = CASE WHEN p.category = 'BOTTOM' THEN 'FIT_BOTTOM' ELSE 'FIT_UPPER' END
                              AND w.code = p.fit)
                          OR (w.code_type = 'THICKNESS' AND w.code = p.thickness)
                          OR (w.code_type = 'FIBER'
                              AND w.code IN (SELECT m.fiber FROM product_materials m WHERE m.product_id = p.id))
                          OR (w.code_type = 'SEASON'
                              AND w.code IN (SELECT s.season FROM product_seasons s WHERE s.product_id = p.id))
                   ), '') AS words,
                   p.status, p.category, p.sub_type, p.brand_id, p.created_at, p.sale_price, p.discount_rate,
                   p.wish_count,
                   coalesce((SELECT sum(d.quantity) FROM variant_daily_sales d
                               JOIN product_variants v ON v.id = d.variant_id
                              WHERE v.product_id = p.id AND d.sale_date BETWEEN :salesFrom AND :salesTo), 0)
                       AS sales_30d,
                   coalesce(rs.rating_sum, 0) AS rating_sum, coalesce(rs.review_count, 0) AS review_count
            FROM products p
            JOIN brands b ON b.id = p.brand_id
            LEFT JOIN product_review_stats rs ON rs.product_id = p.id
            """;

    private static final RowMapper<ProductDocument> DOCUMENT = (rs, rowNum) -> new ProductDocument(rs.getLong("id"),
            rs.getString("name_brand"), rs.getString("words"), rs.getString("status"), rs.getString("category"),
            rs.getString("sub_type"), rs.getLong("brand_id"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant().toEpochMilli(), rs.getInt("sale_price"),
            rs.getInt("discount_rate"), rs.getInt("wish_count"), rs.getInt("sales_30d"), rs.getInt("rating_sum"),
            rs.getInt("review_count"));

    private final JdbcClient jdbc;
    private final Clock clock;

    ProductDocumentReader(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** 번호순으로 준다. 없는 번호는 결과에서 빠진다. */
    List<ProductDocument> findByIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return select("WHERE p.id IN (:ids) ORDER BY p.id").param("ids", ids).query(DOCUMENT).list();
    }

    /** lastId보다 번호가 큰 상품을 번호순으로 limit개까지 준다. */
    List<ProductDocument> findAfter(long lastId, int limit) {
        return select("WHERE p.id > :lastId ORDER BY p.id LIMIT :limit")
                .param("lastId", lastId)
                .param("limit", limit)
                .query(DOCUMENT)
                .list();
    }

    private JdbcClient.StatementSpec select(String condition) {
        LocalDate today = BusinessTime.today(clock);
        return jdbc.sql(SELECT + condition).param("salesFrom", SalesWindow.from(today)).param("salesTo", today);
    }
}
