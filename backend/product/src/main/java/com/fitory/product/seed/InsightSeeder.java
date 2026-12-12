package com.fitory.product.seed;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.seed.InsightSeedGenerator.Attributes;
import com.fitory.product.seed.InsightSeedGenerator.HistoryRow;
import com.fitory.product.seed.InsightSeedGenerator.ProductInput;
import com.fitory.product.seed.InsightSeedGenerator.SalesRow;
import com.fitory.product.seed.InsightSeedGenerator.VariantInput;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 개발 환경에서 상품 시드 다음에 소재 정보, 과거 가격 이력, 최근 판매량, 시나리오 상품을 만든다.
 * 계절 표(product_seasons)가 비어 있을 때만 돈다. 이미 띄운 DB에도 한 번 더해진다.
 * 시나리오 상품의 할인율을 고치면 트리거가 이력을 쓰므로, 마지막에 이력을 비우고 시드 이력으로 채운다.
 * 그래서 시드 전에 가격 변경 API로 남긴 이력도 지워진다(개발 환경 전용).
 */
@Component
@Profile("dev")
@Order(2)
public class InsightSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InsightSeeder.class);

    private final JdbcTemplate jdbc;
    private final InsightSeedProperties props;
    private final SeedProperties seedProps;

    public InsightSeeder(JdbcTemplate jdbc, InsightSeedProperties props, SeedProperties seedProps) {
        this.jdbc = jdbc;
        this.props = props;
        this.seedProps = seedProps;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Long products = jdbc.queryForObject("SELECT count(*) FROM products", Long.class);
        Long seasons = jdbc.queryForObject("SELECT count(*) FROM product_seasons", Long.class);
        if (products == null || products == 0 || seasons == null || seasons > 0) {
            return;
        }
        log.info("할인 사유 시나리오 상품(기준일 {}, 통계값 {}): {}", props.baseDate(), props.source(), seed());
    }

    public Map<SeedScenario, Long> seed() {
        InsightSeedGenerator generator = new InsightSeedGenerator(props, seedProps.randomSeed());
        List<ProductInput> products = load();
        Map<SeedScenario, ProductInput> picked = ScenarioPlans.pick(products);
        Map<Long, ScenarioPlans.Plan> plans = new HashMap<>();
        picked.forEach((scenario, p) -> plans.put(p.id(), ScenarioPlans.plan(scenario, p, props.baseDate())));
        Set<Long> used = new HashSet<>(plans.keySet());
        Map<Long, Instant> arrivals = ScenarioPlans.newArrivals(products, used, props.newArrivalCount(), props.baseDate());

        List<Object[]> launchRows = new ArrayList<>();
        List<Object[]> stockRows = new ArrayList<>();
        List<Object[]> attributeRows = new ArrayList<>();
        List<Object[]> materialRows = new ArrayList<>();
        List<Object[]> seasonRows = new ArrayList<>();
        List<Object[]> historyRows = new ArrayList<>();
        List<Object[]> salesRows = new ArrayList<>();

        for (ProductInput original : products) {
            ScenarioPlans.Plan plan = plans.get(original.id());
            ProductInput p = arrivals.containsKey(original.id())
                    ? original.withCreatedAt(arrivals.get(original.id())) : original;

            Attributes a = generator.attributes(p);
            attributeRows.add(new Object[] {nameOrNull(a.thickness()), nameOrNull(a.sheerness()),
                    nameOrNull(a.stretch()), a.hasLining(), p.id()});
            a.materials().forEach((fiber, percent) -> materialRows.add(new Object[] {p.id(), fiber.name(), percent}));
            a.seasons().forEach(season -> seasonRows.add(new Object[] {p.id(), season.name()}));

            List<HistoryRow> history;
            List<SalesRow> sales;
            if (plan != null) {
                launchRows.add(new Object[] {utc(plan.createdAt()), plan.discountRate(), p.id()});
                plan.stocks().forEach((variantId, quantity) -> stockRows.add(new Object[] {quantity, variantId}));
                history = plan.history();
                sales = plan.sales();
            } else {
                if (arrivals.containsKey(p.id())) {
                    launchRows.add(new Object[] {utc(p.createdAt()), p.discountRate(), p.id()});
                }
                history = generator.history(p);
                sales = generator.sales(p);
            }
            history.forEach(h -> historyRows.add(new Object[] {p.id(), h.listPrice(), h.discountRate(),
                    utc(h.from()), h.to() == null ? null : utc(h.to())}));
            sales.forEach(s -> salesRows.add(new Object[] {s.variantId(), s.date(), s.quantity()}));
        }

        jdbc.batchUpdate("UPDATE products SET created_at = ?, discount_rate = ? WHERE id = ?", launchRows);
        jdbc.batchUpdate("UPDATE stocks SET quantity = ? WHERE variant_id = ?", stockRows);
        jdbc.batchUpdate("UPDATE products SET thickness = ?, sheerness = ?, stretch = ?, has_lining = ? WHERE id = ?",
                attributeRows);
        jdbc.batchUpdate("INSERT INTO product_materials (product_id, fiber, percent) VALUES (?, ?, ?)", materialRows);
        jdbc.batchUpdate("INSERT INTO product_seasons (product_id, season) VALUES (?, ?)", seasonRows);
        // 위에서 할인율을 고칠 때 트리거가 쓴 줄을 지우고 시드 이력으로 채운다
        jdbc.update("DELETE FROM price_histories");
        jdbc.batchUpdate("""
                INSERT INTO price_histories (product_id, list_price, discount_rate, valid_period)
                VALUES (?, ?, ?, tstzrange(?::timestamptz, ?::timestamptz, '[)'))""", historyRows);
        jdbc.batchUpdate("INSERT INTO variant_daily_sales (variant_id, sale_date, quantity) VALUES (?, ?, ?)", salesRows);

        Map<SeedScenario, Long> ids = new EnumMap<>(SeedScenario.class);
        picked.forEach((scenario, p) -> ids.put(scenario, p.id()));
        return ids;
    }

    private List<ProductInput> load() {
        Map<Long, List<VariantInput>> variants = new HashMap<>();
        jdbc.query("""
                SELECT v.product_id, v.id, v.size_label, coalesce(s.quantity, 0) AS quantity
                FROM product_variants v LEFT JOIN stocks s ON s.variant_id = v.id
                ORDER BY v.product_id, v.sort_order, v.id""",
                (RowCallbackHandler) rs -> variants.computeIfAbsent(rs.getLong("product_id"), k -> new ArrayList<>())
                        .add(new VariantInput(rs.getLong("id"), rs.getString("size_label"), rs.getInt("quantity"))));
        return jdbc.query("""
                SELECT id, sub_type, category, list_price, discount_rate, status, created_at
                FROM products ORDER BY id""",
                (rs, n) -> new ProductInput(rs.getLong("id"), rs.getString("sub_type"),
                        Category.valueOf(rs.getString("category")), rs.getInt("list_price"),
                        rs.getInt("discount_rate"), ProductStatus.valueOf(rs.getString("status")),
                        rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                        variants.getOrDefault(rs.getLong("id"), List.of())));
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    private static String nameOrNull(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
