package com.fitory.product.infra;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.Category;
import com.fitory.product.domain.ProductFilter;
import com.fitory.product.domain.ProductListItem;
import com.fitory.product.domain.ProductQueryRepository;
import com.fitory.product.domain.ProductSalesStat;
import com.fitory.product.domain.ProductSort;
import com.fitory.product.domain.ProductSummary;
import com.fitory.product.domain.RatingBaseline;
import com.fitory.product.domain.SalesWindow;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** 목록 조회는 실행되는 SQL을 정확히 알아야 하므로 JPA를 거치지 않고 직접 쓴다. */
@Repository
public class JdbcProductQueryRepository implements ProductQueryRepository {

    /** 목록 항목과 카드가 같은 열을 쓴다. */
    private static final String SUMMARY_COLUMNS = """
            SELECT p.id, b.name AS brand_name, p.name, p.list_price, p.discount_rate, p.sale_price,
                   (SELECT i.path FROM product_images i
                     WHERE i.product_id = p.id AND i.type = 'MAIN'
                     ORDER BY i.sort_order LIMIT 1) AS main_image,
                   NOT EXISTS (SELECT 1 FROM product_variants v
                                 JOIN stocks s ON s.variant_id = v.id
                                WHERE v.product_id = p.id AND s.quantity > 0) AS sold_out
            """;

    private static final String BASE_FROM = " FROM products p JOIN brands b ON b.id = p.brand_id";

    /** 카드 조회용. 뒤에 WHERE부터 붙인다. */
    private static final String SUMMARY_SELECT = SUMMARY_COLUMNS + BASE_FROM + "\n";

    /** 목록 카드. 카드 조회(SUMMARY_COLUMNS)에 브랜드 번호, 상태, 별점 사본을 더한다. */
    private static final String LIST_COLUMNS = """
            SELECT p.id, p.brand_id, b.name AS brand_name, p.name, p.list_price, p.discount_rate, p.sale_price,
                   p.status, p.wish_count,
                   (SELECT i.path FROM product_images i
                     WHERE i.product_id = p.id AND i.type = 'MAIN'
                     ORDER BY i.sort_order LIMIT 1) AS main_image,
                   NOT EXISTS (SELECT 1 FROM product_variants v
                                 JOIN stocks s ON s.variant_id = v.id
                                WHERE v.product_id = p.id AND s.quantity > 0) AS sold_out,
                   coalesce(rs.review_count, 0) AS review_count,
                   CASE WHEN rs.review_count > 0 THEN round(rs.rating_sum::numeric / rs.review_count, 1) END
                       AS rating_average
            """;

    private static final String LIST_FROM = BASE_FROM + " LEFT JOIN product_review_stats rs ON rs.product_id = p.id";

    private static final RowMapper<ProductListItem> LIST_ITEM = (rs, rowNum) -> {
        BigDecimal rating = rs.getBigDecimal("rating_average");
        return new ProductListItem(rs.getLong("id"), rs.getLong("brand_id"), rs.getString("brand_name"),
                rs.getString("name"), rs.getString("main_image"), rs.getInt("list_price"),
                rs.getInt("discount_rate"), rs.getInt("sale_price"), rs.getBoolean("sold_out"),
                rs.getString("status"), rating == null ? null : rating.doubleValue(), rs.getInt("review_count"),
                rs.getInt("wish_count"), false);
    };

    private static final RowMapper<ProductSummary> SUMMARY = (rs, rowNum) -> new ProductSummary(rs.getLong("id"),
            rs.getString("brand_name"), rs.getString("name"), rs.getString("main_image"), rs.getInt("list_price"),
            rs.getInt("discount_rate"), rs.getInt("sale_price"), rs.getBoolean("sold_out"));

    private final JdbcClient jdbc;
    private final Clock clock;

    public JdbcProductQueryRepository(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    public long count(ProductFilter filter) {
        return bind(jdbc.sql("SELECT count(*)" + from(filter) + " WHERE " + where(filter)), filter)
                .query(Long.class).single();
    }

    @Override
    public List<ProductListItem> findPage(ProductFilter filter, ProductSort sort, RatingBaseline baseline, int limit,
                                          long offset) {
        String sql = LIST_COLUMNS + from(filter) + " WHERE %s ORDER BY %s LIMIT :limit OFFSET :offset"
                .formatted(where(filter), orderBy(sort));
        JdbcClient.StatementSpec spec = bind(jdbc.sql(sql), filter)
                .param("limit", limit)
                .param("offset", offset);
        if (sort == ProductSort.SALES_DESC) {
            LocalDate today = BusinessTime.today(clock);
            spec = spec.param("salesFrom", SalesWindow.from(today)).param("salesTo", today);
        }
        if (sort == ProductSort.RATING_DESC) {
            spec = spec.param("priorMean", baseline.averageRating()).param("priorCount", baseline.priorCount());
        }
        return spec.query(LIST_ITEM).list();
    }

    @Override
    public List<ProductListItem> findCards(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, ProductListItem> cards = jdbc.sql(LIST_COLUMNS + LIST_FROM
                        + " WHERE p.id IN (:ids) AND p.status = 'ON_SALE'")
                .param("ids", ids)
                .query(LIST_ITEM)
                .list()
                .stream()
                .collect(Collectors.toMap(ProductListItem::id, Function.identity()));
        return ids.stream().map(cards::get).filter(Objects::nonNull).toList();
    }

    @Override
    public List<ProductSummary> findOnSaleByIds(Collection<Long> ids) {
        return jdbc.sql(SUMMARY_SELECT + "WHERE p.id IN (:ids) AND p.status = 'ON_SALE' ORDER BY p.id")
                .param("ids", ids)
                .query(SUMMARY)
                .list();
    }

    @Override
    public List<ProductSalesStat> findOnSaleStats(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                        SELECT p.id, p.category, p.sub_type, p.created_at,
                               coalesce((SELECT sum(d.quantity) FROM variant_daily_sales d
                                           JOIN product_variants v ON v.id = d.variant_id
                                          WHERE v.product_id = p.id AND d.sale_date BETWEEN :from AND :to), 0) AS sales
                        FROM products p
                        WHERE p.status = 'ON_SALE'
                        ORDER BY p.id""")
                .param("from", from)
                .param("to", to)
                .query((rs, n) -> new ProductSalesStat(rs.getLong("id"), Category.valueOf(rs.getString("category")),
                        rs.getString("sub_type"), rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                        rs.getInt("sales")))
                .list();
    }

    @Override
    public long countWishes(long memberId) {
        return jdbc.sql("SELECT count(*) FROM wishes WHERE member_id = ?").param(memberId).query(Long.class).single();
    }

    @Override
    public List<ProductListItem> findWishes(long memberId, int limit, long offset) {
        return jdbc.sql(LIST_COLUMNS + LIST_FROM + """
                         JOIN wishes w ON w.product_id = p.id
                        WHERE w.member_id = :memberId
                        ORDER BY w.created_at DESC, p.id DESC
                        LIMIT :limit OFFSET :offset""")
                .param("memberId", memberId)
                .param("limit", limit)
                .param("offset", offset)
                .query(LIST_ITEM)
                .list()
                .stream()
                .map(item -> item.withWished(true))
                .toList();
    }

    /** 별점 사본은 늘 붙이고, 검색할 때만 문서 테이블을 붙인다. 문서가 없는 상품은 검색 결과에서 빠진다. */
    private static String from(ProductFilter filter) {
        return filter.hasQuery() ? LIST_FROM + " JOIN product_search ps ON ps.product_id = p.id" : LIST_FROM;
    }

    private static String where(ProductFilter filter) {
        List<String> conditions = new ArrayList<>(List.of("p.status = 'ON_SALE'"));
        if (filter.category() != null) {
            conditions.add("p.category = :category");
        }
        if (filter.subType() != null) {
            conditions.add("p.sub_type = :subType");
        }
        if (filter.brandId() != null) {
            conditions.add("p.brand_id = :brandId");
        }
        if (filter.hasQuery()) {
            conditions.add("ps.document @@ to_tsquery('simple', :query)");
        }
        return String.join(" AND ", conditions);
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec spec, ProductFilter filter) {
        if (filter.category() != null) {
            spec = spec.param("category", filter.category().name());
        }
        if (filter.subType() != null) {
            spec = spec.param("subType", filter.subType());
        }
        if (filter.brandId() != null) {
            spec = spec.param("brandId", filter.brandId());
        }
        if (filter.hasQuery()) {
            spec = spec.param("query", filter.tsQuery());
        }
        return spec;
    }

    /** 정렬 값이 같은 상품의 순서가 페이지마다 흔들리지 않도록 id를 덧붙인다. 값은 enum에서만 오므로 SQL에 직접 넣어도 안전하다. */
    private static String orderBy(ProductSort sort) {
        return switch (sort) {
            case LATEST -> "p.created_at DESC, p.id DESC";
            case PRICE_ASC -> "p.sale_price ASC, p.id ASC";
            case PRICE_DESC -> "p.sale_price DESC, p.id DESC";
            case DISCOUNT_DESC -> "p.discount_rate DESC, p.id DESC";
            case SALES_DESC -> """
                    (SELECT coalesce(sum(d.quantity), 0) FROM variant_daily_sales d
                       JOIN product_variants v ON v.id = d.variant_id
                      WHERE v.product_id = p.id AND d.sale_date BETWEEN :salesFrom AND :salesTo) DESC, p.id ASC""";
            case RATING_DESC -> """
                    (coalesce(rs.rating_sum, 0) + :priorMean * :priorCount)
                        / (coalesce(rs.review_count, 0) + :priorCount) DESC,
                    coalesce(rs.review_count, 0) DESC, p.id ASC""";
            case WISH_DESC -> "p.wish_count DESC, p.created_at DESC, p.id DESC";
            case RELEVANCE -> "ts_rank(ps.document, to_tsquery('simple', :query)) DESC, p.created_at DESC, p.id DESC";
        };
    }
}
