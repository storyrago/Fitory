package com.fitory.product.seed;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.seed.InsightSeedGenerator.HistoryRow;
import com.fitory.product.seed.InsightSeedGenerator.ProductInput;
import com.fitory.product.seed.InsightSeedGenerator.SalesRow;
import com.fitory.product.seed.InsightSeedGenerator.VariantInput;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntBinaryOperator;

/** 시나리오 상품을 고르고, 그 상품의 출시일·할인율·재고·가격 이력·판매량을 정한다. */
final class ScenarioPlans {

    record Plan(Instant createdAt, int discountRate, Map<Long, Integer> stocks, List<HistoryRow> history,
                List<SalesRow> sales) {}

    /** 최근 30일 판매를 재고 합과 같게 한다(판매 속도로 30일분). */
    private static final int SAME_AS_STOCK = -1;
    private static final Duration LAUNCH_HOUR = Duration.ofHours(10);

    private ScenarioPlans() {}

    static Map<SeedScenario, ProductInput> pick(List<ProductInput> products) {
        Map<SeedScenario, ProductInput> picked = new EnumMap<>(SeedScenario.class);
        Set<Long> used = new HashSet<>();
        for (SeedScenario scenario : SeedScenario.values()) {
            ProductInput found = products.stream()
                    .filter(p -> p.status() == ProductStatus.ON_SALE && p.id() % SeedGenerator.SOLD_OUT_EVERY != 0)
                    .filter(p -> scenario.subTypes.contains(p.subType()) && !used.contains(p.id()))
                    .filter(p -> p.variants().stream().filter(v -> !"FREE".equals(v.label())).count() >= scenario.minSizes)
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("시나리오 상품을 찾지 못했습니다: " + scenario));
            picked.put(scenario, found);
            used.add(found.id());
        }
        return picked;
    }

    /** 시나리오가 아닌 판매 중 상품 중 번호가 상품 수의 절반보다 큰 첫 count개. 출시를 3, 8, 13 ...일 전으로 옮긴다. */
    static Map<Long, Instant> newArrivals(List<ProductInput> products, Set<Long> used, int count, LocalDate base) {
        Map<Long, Instant> arrivals = new LinkedHashMap<>();
        long half = products.size() / 2;
        for (ProductInput p : products) {
            if (arrivals.size() == count) {
                break;
            }
            if (p.id() > half && p.status() == ProductStatus.ON_SALE && p.id() % SeedGenerator.SOLD_OUT_EVERY != 0
                    && !used.contains(p.id())) {
                arrivals.put(p.id(), launchAt(base, 3 + 5 * arrivals.size()));
            }
        }
        return arrivals;
    }

    static Plan plan(SeedScenario scenario, ProductInput p, LocalDate base) {
        return switch (scenario) {
            case LONG_DISCOUNT -> build(p, base, 200, 30, 120, each(p, 20), SAME_AS_STOCK, 0);
            case OFF_SEASON_DAY_50 -> build(p, base, 250, 40, 50, each(p, 15), SAME_AS_STOCK, 0);
            case OFF_SEASON_DAY_70 -> build(p, base, 250, 40, 70, each(p, 15), SAME_AS_STOCK, 0);
            case OVERSTOCK -> build(p, base, 60, 20, 10, split(p, 240), 45, 0);
            case SALES_STOPPED -> build(p, base, 45, 20, 10, split(p, 120), 0, 10);
            case SALES_STOPPED_LOW_STOCK -> build(p, base, 45, 20, 10, split(p, 29), 0, 10);
            case BROKEN_SIZES -> build(p, base, 100, 20, 15, pattern(p, (i, n) -> i == 1 ? 0 : 20), SAME_AS_STOCK, 0);
            case BROKEN_SIZES_EDGES_SOLD_OUT ->
                    build(p, base, 100, 20, 15, pattern(p, (i, n) -> i == 0 || i == n - 1 ? 0 : 20), SAME_AS_STOCK, 0);
            case NO_REASON -> build(p, base, 100, 15, 20, each(p, 20), SAME_AS_STOCK, 0);
            case NEW_PRODUCT -> build(p, base, 10, 10, null, each(p, 70), 0, 0);
        };
    }

    private static Instant launchAt(LocalDate base, int daysAgo) {
        return BusinessTime.startOfDay(base.minusDays(daysAgo)).plus(LAUNCH_HOUR);
    }

    /**
     * discountDaysAgo가 null이면 출시부터 할인했다. 최근 판매는 기준일부터 하루씩 거슬러 올라가며 재고가 있는 사이즈에 돌아가며 한 벌씩 놓는다.
     * olderSales는 40일 전(판매 집계 기간 밖)에 놓는다.
     */
    private static Plan build(ProductInput p, LocalDate base, int launchDaysAgo, int discountRate,
                              Integer discountDaysAgo, Map<Long, Integer> stocks, int recentSales, int olderSales) {
        Instant createdAt = launchAt(base, launchDaysAgo);
        List<HistoryRow> history;
        if (discountDaysAgo == null) {
            history = List.of(new HistoryRow(createdAt, null, p.listPrice(), discountRate));
        } else {
            Instant start = BusinessTime.startOfDay(base.minusDays(discountDaysAgo));
            history = List.of(new HistoryRow(createdAt, start, p.listPrice(), 0),
                    new HistoryRow(start, null, p.listPrice(), discountRate));
        }
        int total = stocks.values().stream().mapToInt(Integer::intValue).sum();
        int recent = recentSales == SAME_AS_STOCK ? total : recentSales;
        List<Long> stocked = p.variants().stream().map(VariantInput::id).filter(id -> stocks.get(id) > 0).toList();
        TreeMap<LocalDate, TreeMap<Long, Integer>> counts = new TreeMap<>();
        for (int i = 0; i < recent; i++) {
            counts.computeIfAbsent(base.minusDays(i % 30), k -> new TreeMap<>())
                    .merge(stocked.get(i % stocked.size()), 1, Integer::sum);
        }
        for (int i = 0; i < olderSales; i++) {
            counts.computeIfAbsent(base.minusDays(40), k -> new TreeMap<>())
                    .merge(stocked.get(i % stocked.size()), 1, Integer::sum);
        }
        List<SalesRow> sales = new ArrayList<>();
        counts.forEach((date, byVariant) -> byVariant.forEach((variantId, q) -> sales.add(new SalesRow(variantId, date, q))));
        return new Plan(createdAt, discountRate, stocks, history, sales);
    }

    private static Map<Long, Integer> each(ProductInput p, int quantity) {
        return pattern(p, (i, n) -> quantity);
    }

    /** total을 사이즈 수로 나누고 나머지는 앞 사이즈부터 한 벌씩 더한다. 사이즈마다 1벌 이상이다. */
    private static Map<Long, Integer> split(ProductInput p, int total) {
        int n = p.variants().size();
        return pattern(p, (i, size) -> total / n + (i < total % n ? 1 : 0));
    }

    private static Map<Long, Integer> pattern(ProductInput p, IntBinaryOperator quantityAt) {
        Map<Long, Integer> stocks = new LinkedHashMap<>();
        List<VariantInput> variants = p.variants();
        for (int i = 0; i < variants.size(); i++) {
            stocks.put(variants.get(i).id(), quantityAt.applyAsInt(i, variants.size()));
        }
        return stocks;
    }
}
