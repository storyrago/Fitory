package com.fitory.product.insight;

import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.Season;
import com.fitory.product.insight.ProductInsightSnapshot.SizeStock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** 할인 사유 계산에 필요한 값을 읽기만 한다. 다른 패키지의 테이블을 고치지 않는다. */
@Component
class InsightReader {

    record ProductRow(ProductStatus status, int discountRate, Instant createdAt) {}

    private final JdbcClient jdbc;

    InsightReader(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<ProductRow> product(long productId) {
        return jdbc.sql("SELECT status, discount_rate, created_at FROM products WHERE id = ?")
                .param(productId)
                .query((rs, n) -> new ProductRow(ProductStatus.valueOf(rs.getString("status")),
                        rs.getInt("discount_rate"), rs.getObject("created_at", OffsetDateTime.class).toInstant()))
                .optional();
    }

    Set<Season> seasons(long productId) {
        Set<Season> seasons = EnumSet.noneOf(Season.class);
        jdbc.sql("SELECT season FROM product_seasons WHERE product_id = ?").param(productId)
                .query(String.class).list().forEach(s -> seasons.add(Season.valueOf(s)));
        return seasons;
    }

    List<SizeStock> sizes(long productId) {
        return jdbc.sql("""
                SELECT v.size_label, coalesce(s.quantity, 0) AS quantity
                FROM product_variants v LEFT JOIN stocks s ON s.variant_id = v.id
                WHERE v.product_id = ? ORDER BY v.sort_order, v.id""")
                .param(productId)
                .query((rs, n) -> new SizeStock(rs.getString("size_label"), rs.getInt("quantity")))
                .list();
    }

    /** from부터 to까지(둘 다 포함) 상품 전체 판매량. */
    int sales(long productId, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                SELECT coalesce(sum(d.quantity), 0)
                FROM variant_daily_sales d JOIN product_variants v ON v.id = d.variant_id
                WHERE v.product_id = ? AND d.sale_date BETWEEN ? AND ?""")
                .params(productId, from, to)
                .query(Integer.class).single();
    }

    List<PricePeriod> history(long productId) {
        return jdbc.sql("""
                SELECT lower(valid_period) AS from_at, upper(valid_period) AS to_at, list_price, discount_rate
                FROM price_histories WHERE product_id = ? ORDER BY lower(valid_period)""")
                .param(productId)
                .query((rs, n) -> {
                    OffsetDateTime to = rs.getObject("to_at", OffsetDateTime.class);
                    return new PricePeriod(rs.getObject("from_at", OffsetDateTime.class).toInstant(),
                            to == null ? null : to.toInstant(), rs.getInt("list_price"), rs.getInt("discount_rate"));
                })
                .list();
    }
}
