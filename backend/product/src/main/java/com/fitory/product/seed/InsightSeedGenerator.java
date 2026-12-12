package com.fitory.product.seed;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.Category;
import com.fitory.product.domain.Fiber;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.Season;
import com.fitory.product.domain.Sheerness;
import com.fitory.product.domain.Stretch;
import com.fitory.product.domain.Thickness;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * 상품 하나의 소재 정보, 과거 가격 이력, 최근 판매량을 만든다. 상품마다 (기준값, 상품 번호)로 난수를 새로 시작하므로
 * 같은 설정이면 언제 어떤 순서로 만들어도 결과가 같다. 소재·이력·판매량은 서로 다른 난수를 써서 한쪽을 고쳐도 다른 쪽이 밀리지 않는다.
 */
public class InsightSeedGenerator {

    public record VariantInput(long id, String label, int quantity) {}

    public record ProductInput(long id, String subType, Category category, int listPrice, int discountRate,
                               ProductStatus status, Instant createdAt, List<VariantInput> variants) {

        public ProductInput withCreatedAt(Instant createdAt) {
            return new ProductInput(id, subType, category, listPrice, discountRate, status, createdAt, variants);
        }
    }

    public record Attributes(Thickness thickness, Sheerness sheerness, Stretch stretch, Boolean hasLining,
                             Map<Fiber, Integer> materials, Set<Season> seasons) {}

    public record HistoryRow(Instant from, Instant to, int listPrice, int discountRate) {}

    public record SalesRow(long variantId, LocalDate date, int quantity) {}

    /** 할인하지 않는 상품 중 과거에 기간 한정 세일을 한 번 한 비율(%). */
    static final int PAST_SALE_PERCENT = 40;
    /** 할인 중인 상품 중 지금 할인 전에 기간 한정 세일을 한 번 더 한 비율(%). */
    static final int EARLIER_SALE_PERCENT = 50;

    private record Segment(LocalDate start, int discountRate) {}

    private final InsightSeedProperties props;
    private final long seed;

    public InsightSeedGenerator(InsightSeedProperties props, long seed) {
        this.props = props;
        this.seed = seed;
    }

    public Attributes attributes(ProductInput p) {
        Random r = new Random(seed * 3_000_017L + p.id());
        MaterialRules.Rule rule = MaterialRules.of(p.subType());
        Map<Fiber, Integer> blend = rule.blends().get(r.nextInt(rule.blends().size()));
        Thickness thickness = rule.thickness().get(r.nextInt(rule.thickness().size()));
        Sheerness sheerness = rule.sheerness().get(r.nextInt(rule.sheerness().size()));
        Stretch stretch = rule.stretch().get(r.nextInt(rule.stretch().size()));
        Boolean lining = p.category() == Category.OUTER && rule.liningPercent() != null
                ? r.nextInt(100) < rule.liningPercent() : null;
        return new Attributes(thickness, sheerness, stretch, lining, blend, rule.seasons());
    }

    /**
     * 출시부터 기준일까지의 가격 이력. 정가는 바꾸지 않고 할인율만 바뀐다. 마지막 줄은 지금 가격이고 열려 있다.
     * 지금 할인 중이면 할인은 기준일에서 7~100일 전에 시작했다(설계서와 다른 점 14). 그 전에 기간 한정 세일이 있었을 수 있다.
     * 기간 한정 세일의 시작은 출시 뒤 첫 할인 시점 분포를, 폭은 할인 폭 비중을 따른다.
     */
    public List<HistoryRow> history(ProductInput p) {
        Random r = new Random(seed * 4_000_037L + p.id());
        LocalDate launch = BusinessTime.date(p.createdAt());
        LocalDate base = props.baseDate();
        List<Segment> segments = new ArrayList<>();
        if (p.discountRate() == 0) {
            segments.add(new Segment(launch, 0));
            if (r.nextInt(100) < PAST_SALE_PERCENT) {
                addShortSale(r, segments, launch, base.minusDays(7));
            }
        } else {
            int age = props.markdownAgeMinDays() + r.nextInt(props.markdownAgeMaxDays() - props.markdownAgeMinDays() + 1);
            LocalDate start = base.minusDays(age);
            if (!start.isAfter(launch)) {
                segments.add(new Segment(launch, p.discountRate()));
            } else {
                segments.add(new Segment(launch, 0));
                if (r.nextInt(100) < EARLIER_SALE_PERCENT) {
                    addShortSale(r, segments, launch, start.minusDays(7));
                }
                segments.add(new Segment(start, p.discountRate()));
            }
        }
        List<HistoryRow> rows = new ArrayList<>();
        for (int i = 0; i < segments.size(); i++) {
            Instant from = i == 0 ? p.createdAt() : BusinessTime.startOfDay(segments.get(i).start());
            Instant to = i + 1 < segments.size() ? BusinessTime.startOfDay(segments.get(i + 1).start()) : null;
            rows.add(new HistoryRow(from, to, p.listPrice(), segments.get(i).discountRate()));
        }
        return rows;
    }

    /** 출시 뒤 첫 할인 시점에 14~28일짜리 세일을 넣는다. mustEndBefore 전에 끝나지 않으면 넣지 않는다. */
    private void addShortSale(Random r, List<Segment> segments, LocalDate launch, LocalDate mustEndBefore) {
        LocalDate start = launch.plusDays(firstMarkdownDays(r));
        LocalDate end = start.plusDays(14 + r.nextInt(15));
        if (end.isBefore(mustEndBefore)) {
            segments.add(new Segment(start, depth(r)));
            segments.add(new Segment(end, 0));
        }
    }

    /** 분위 다섯 개 중 하나를 고르고 ±7일 흔든다. 최소 7일. */
    private int firstMarkdownDays(Random r) {
        List<Integer> days = props.firstMarkdownDays();
        return Math.max(7, days.get(r.nextInt(days.size())) + r.nextInt(15) - 7);
    }

    private int depth(Random r) {
        TreeMap<Integer, Integer> weights = new TreeMap<>(props.markdownDepthWeights());
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        int roll = r.nextInt(total);
        for (Map.Entry<Integer, Integer> e : weights.entrySet()) {
            roll -= e.getValue();
            if (roll < 0) {
                return e.getKey();
            }
        }
        return weights.lastKey();
    }

    /**
     * 최근 판매량. 하루 판매 속도 = 재고 ÷ 판매 소진 일수(로그 정규, 가설값)이고, 여기에 출시 뒤 주차 계수와 월 계수를 곱한
     * 값을 평균으로 포아송 난수를 뽑는다. 사이즈마다 (재고 + 1)에 비례해 나눈다.
     * 판매 중이고 재고가 있으면 최근 30일 판매가 하나 이상 되게 한다(시드가 재고 정리로 넘치지 않게).
     */
    public List<SalesRow> sales(ProductInput p) {
        int total = p.variants().stream().mapToInt(VariantInput::quantity).sum();
        if (p.status() != ProductStatus.ON_SALE || total == 0) {
            return List.of();
        }
        Random r = new Random(seed * 5_000_011L + p.id());
        LocalDate launch = BusinessTime.date(p.createdAt());
        LocalDate base = props.baseDate();
        double supplyDays = Math.clamp(Math.exp(Math.log(props.supplyDaysMedian())
                + props.supplyDaysSigma() * r.nextGaussian()), 5.0, 400.0);
        double baseRate = total / supplyDays;
        double baseMonth = props.monthFactors().get(base.getMonthValue() - 1);
        LocalDate first = base.minusDays(props.salesHistoryDays() - 1L);
        LocalDate from = launch.isAfter(first) ? launch : first;

        TreeMap<LocalDate, TreeMap<Long, Integer>> counts = new TreeMap<>();
        for (LocalDate d = from; !d.isAfter(base); d = d.plusDays(1)) {
            int week = (int) (ChronoUnit.DAYS.between(launch, d) / 7);
            double launchFactor = week < props.launchWeekFactors().size() ? props.launchWeekFactors().get(week) : 1.0;
            double lambda = baseRate * launchFactor * props.monthFactors().get(d.getMonthValue() - 1) / baseMonth;
            int n = poisson(r, lambda);
            for (int i = 0; i < n; i++) {
                counts.computeIfAbsent(d, k -> new TreeMap<>()).merge(pickVariant(r, p.variants()), 1, Integer::sum);
            }
        }
        LocalDate recentFrom = base.minusDays(29);
        boolean soldRecently = counts.tailMap(recentFrom, true).values().stream()
                .anyMatch(byVariant -> !byVariant.isEmpty());
        if (!soldRecently) {
            VariantInput most = p.variants().stream().max(Comparator.comparingInt(VariantInput::quantity)).orElseThrow();
            LocalDate day = base.minusDays(1).isBefore(launch) ? launch : base.minusDays(1);
            counts.computeIfAbsent(day, k -> new TreeMap<>()).merge(most.id(), 1, Integer::sum);
        }
        List<SalesRow> rows = new ArrayList<>();
        counts.forEach((date, byVariant) -> byVariant.forEach((variantId, q) -> rows.add(new SalesRow(variantId, date, q))));
        return rows;
    }

    private static long pickVariant(Random r, List<VariantInput> variants) {
        int total = variants.stream().mapToInt(v -> v.quantity() + 1).sum();
        int roll = r.nextInt(total);
        for (VariantInput v : variants) {
            roll -= v.quantity() + 1;
            if (roll < 0) {
                return v.id();
            }
        }
        return variants.getLast().id();
    }

    /** 크누스의 방법. 시드의 람다는 수백을 넘지 않아 exp(-lambda)가 0으로 떨어지지 않는다. */
    static int poisson(Random r, double lambda) {
        if (lambda <= 0) {
            return 0;
        }
        double limit = Math.exp(-lambda);
        double product = 1;
        int k = 0;
        do {
            k++;
            product *= r.nextDouble();
        } while (product > limit);
        return k - 1;
    }
}
