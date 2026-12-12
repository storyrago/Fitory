package com.fitory.product.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.insight.DiscountReason;
import com.fitory.product.insight.PriceInsight;
import com.fitory.product.insight.PriceInsightService;
import com.fitory.product.support.IntegrationTest;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class InsightSeederTest extends IntegrationTest {

    static final LocalDate BASE = LocalDate.parse("2026-12-12");
    static final int PRODUCTS = 600;

    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired CodeTable codes;
    @Autowired InsightSeedProperties props;
    @Autowired PriceInsightService insights;

    @TempDir
    Path imageDir;

    private InsightSeeder seeder() {
        return new InsightSeeder(jdbcTemplate, props, seedProps());
    }

    private SeedProperties seedProps() {
        return new SeedProperties(PRODUCTS, 30, 20261130L, false, imageDir);
    }

    private Map<SeedScenario, Long> seedAll() {
        new ProductSeeder(jdbcTemplate, codes, seedProps()).run(null);
        return seeder().seed();
    }

    private long count(String sql, Object... params) {
        return jdbc.sql(sql).params(params).query(Long.class).single();
    }

    private static String kind(DiscountReason r) {
        return switch (r) {
            case DiscountReason.OffSeason o -> "OFF_SEASON";
            case DiscountReason.Overstock o -> "OVERSTOCK";
            case DiscountReason.BrokenSizes b -> "BROKEN_SIZES";
            case DiscountReason.LongDiscount l -> "LONG_DISCOUNT";
        };
    }

    @Test
    void 시나리오_상품마다_기대한_사유가_붙는다() {
        Map<SeedScenario, Long> ids = seedAll();

        assertThat(ids).hasSize(SeedScenario.values().length);
        for (SeedScenario scenario : SeedScenario.values()) {
            PriceInsight insight = insights.insight(ids.get(scenario), BASE);
            assertThat(insight.evaluated()).as(scenario.name()).isTrue();
            assertThat(insight.reasons().stream().map(InsightSeederTest::kind).toList())
                    .as(scenario.name()).isEqualTo(scenario.expectedKinds);
        }
    }

    @Test
    void 재고_정리는_30퍼센트_이하이고_사유_없음은_20퍼센트_이상이다() {
        seedAll();

        List<PriceInsight> evaluated = new ArrayList<>();
        for (long id = 1; id <= PRODUCTS; id++) {
            PriceInsight insight = insights.insight(id, BASE);
            if (insight.evaluated()) {
                evaluated.add(insight);
            }
        }
        double overstock = evaluated.stream()
                .filter(i -> i.reasons().stream().anyMatch(r -> r instanceof DiscountReason.Overstock)).count()
                / (double) evaluated.size();
        double none = evaluated.stream().filter(i -> i.reasons().isEmpty()).count() / (double) evaluated.size();

        assertThat(evaluated).hasSizeGreaterThan(100);
        assertThat(overstock).as("재고 정리 비율 %.2f, 사유 없음 비율 %.2f", overstock, none).isLessThanOrEqualTo(0.30);
        assertThat(none).as("재고 정리 비율 %.2f, 사유 없음 비율 %.2f", overstock, none).isGreaterThanOrEqualTo(0.20);
    }

    @Test
    void 모든_상품이_소재와_계절과_가격_이력과_판매량_규칙을_지킨다() {
        Map<SeedScenario, Long> ids = seedAll();

        assertThat(count("SELECT count(*) FROM products p WHERE NOT EXISTS "
                + "(SELECT 1 FROM product_materials m WHERE m.product_id = p.id)")).isZero();
        assertThat(count("SELECT count(*) FROM (SELECT product_id FROM product_materials "
                + "GROUP BY product_id HAVING sum(percent) <> 100) x")).isZero();
        assertThat(count("SELECT count(*) FROM products p WHERE NOT EXISTS "
                + "(SELECT 1 FROM product_seasons s WHERE s.product_id = p.id)")).isZero();
        assertThat(count("SELECT count(*) FROM products WHERE thickness IS NULL")).isZero();
        // 열린 줄이 상품마다 하나이고 지금 가격과 같다
        assertThat(count("""
                SELECT count(*) FROM products p
                LEFT JOIN price_histories h ON h.product_id = p.id AND upper_inf(h.valid_period)
                WHERE h.product_id IS NULL OR h.list_price <> p.list_price OR h.discount_rate <> p.discount_rate""")).isZero();
        // 첫 줄은 출시 시각에 시작한다
        assertThat(count("""
                SELECT count(*) FROM products p
                WHERE (SELECT min(lower(valid_period)) FROM price_histories h WHERE h.product_id = p.id) <> p.created_at""")).isZero();
        // 판매 중이고 재고가 있으면 최근 30일 판매가 있다. 판매 없음을 일부러 만든 시나리오만 예외다
        List<Long> silent = jdbc.sql("""
                SELECT p.id FROM products p
                WHERE p.status = 'ON_SALE'
                  AND EXISTS (SELECT 1 FROM product_variants v JOIN stocks s ON s.variant_id = v.id
                              WHERE v.product_id = p.id AND s.quantity > 0)
                  AND NOT EXISTS (SELECT 1 FROM variant_daily_sales d JOIN product_variants v ON v.id = d.variant_id
                                  WHERE v.product_id = p.id AND d.sale_date BETWEEN ? AND ?)""")
                .params(BASE.minusDays(29), BASE).query(Long.class).list();
        assertThat(silent).isSubsetOf(Set.of(ids.get(SeedScenario.SALES_STOPPED),
                ids.get(SeedScenario.SALES_STOPPED_LOW_STOCK), ids.get(SeedScenario.NEW_PRODUCT)));
        // 출시 30일 미만 상품: 신상품 6개 + NEW_PRODUCT
        assertThat(count("SELECT count(*) FROM products WHERE created_at >= ?",
                BASE.minusDays(29).atStartOfDay(BusinessTime.ZONE).toOffsetDateTime()))
                .isEqualTo(props.newArrivalCount() + 1);
    }

    @Test
    void 소재_정보가_이미_있거나_상품이_없으면_다시_만들지_않는다() {
        seeder().run(null);
        assertThat(count("SELECT count(*) FROM product_seasons")).isZero();

        seedAll();
        long histories = count("SELECT count(*) FROM price_histories");
        long sales = count("SELECT count(*) FROM variant_daily_sales");

        seeder().run(null);

        assertThat(count("SELECT count(*) FROM price_histories")).isEqualTo(histories);
        assertThat(count("SELECT count(*) FROM variant_daily_sales")).isEqualTo(sales);
    }
}
