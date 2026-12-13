package com.fitory.ranking.infra;

import com.fitory.ranking.domain.Category;
import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.ProductStatRepository;
import com.fitory.ranking.domain.RatingBaseline;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcProductStatRepository implements ProductStatRepository {

    private static final String COLUMNS =
            "product_id, category, sub_type, launched_at, sales_30d, review_count, rating_sum";

    private static final RowMapper<ProductStat> ROW = (rs, n) -> new ProductStat(rs.getLong("product_id"),
            Category.valueOf(rs.getString("category")), rs.getString("sub_type"),
            rs.getObject("launched_at", LocalDate.class), rs.getInt("sales_30d"), rs.getInt("review_count"),
            rs.getLong("rating_sum"));

    private final JdbcClient jdbc;

    public JdbcProductStatRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void replaceAll(List<ProductStat> stats, RatingBaseline baseline, Instant syncedAt) {
        OffsetDateTime at = OffsetDateTime.ofInstant(syncedAt, ZoneOffset.UTC);
        jdbc.sql("DELETE FROM product_stats").update();
        for (ProductStat s : stats) {
            jdbc.sql("INSERT INTO product_stats (" + COLUMNS + ", synced_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")
                    .params(s.productId(), s.category().name(), s.subType(), s.launchedAt(), s.sales30d(),
                            s.reviewCount(), s.ratingSum(), at)
                    .update();
        }
        jdbc.sql("""
                INSERT INTO rating_baseline (id, mean_rating, prior_count, synced_at) VALUES (1, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET mean_rating = EXCLUDED.mean_rating,
                                               prior_count = EXCLUDED.prior_count,
                                               synced_at = EXCLUDED.synced_at""")
                .params(baseline.meanRating(), baseline.priorCount(), at)
                .update();
    }

    @Override
    public Optional<RatingBaseline> baseline() {
        return jdbc.sql("SELECT mean_rating, prior_count FROM rating_baseline WHERE id = 1")
                .query((rs, n) -> new RatingBaseline(rs.getBigDecimal("mean_rating"), rs.getInt("prior_count")))
                .optional();
    }

    @Override
    public List<ProductStat> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM product_stats ORDER BY product_id").query(ROW).list();
    }

    @Override
    public long count(Category category, String subType) {
        return bind(jdbc.sql("SELECT count(*) FROM product_stats WHERE " + where(category, subType)), category, subType)
                .query(Long.class).single();
    }

    @Override
    public List<ProductStat> findBySales(Category category, String subType, int limit, long offset) {
        String sql = "SELECT " + COLUMNS + " FROM product_stats WHERE " + where(category, subType)
                + " ORDER BY sales_30d DESC, product_id LIMIT :limit OFFSET :offset";
        return bind(jdbc.sql(sql), category, subType)
                .param("limit", limit)
                .param("offset", offset)
                .query(ROW)
                .list();
    }

    @Override
    public boolean exists(long productId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM product_stats WHERE product_id = ?)")
                .param(productId).query(Boolean.class).single();
    }

    private static String where(Category category, String subType) {
        List<String> conditions = new ArrayList<>();
        if (category != null) {
            conditions.add("category = :category");
        }
        if (subType != null) {
            conditions.add("sub_type = :subType");
        }
        return conditions.isEmpty() ? "TRUE" : String.join(" AND ", conditions);
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec spec, Category category, String subType) {
        if (category != null) {
            spec = spec.param("category", category.name());
        }
        return subType == null ? spec : spec.param("subType", subType);
    }
}
