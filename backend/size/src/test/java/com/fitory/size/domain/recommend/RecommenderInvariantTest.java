package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.HIP;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.MeasurementItem.WAIST;
import static com.fitory.size.domain.recommend.RecommendFixtures.bottom;
import static com.fitory.size.domain.recommend.RecommendFixtures.cm;
import static com.fitory.size.domain.recommend.RecommendFixtures.garment;
import static com.fitory.size.domain.recommend.RecommendFixtures.sizes;
import static com.fitory.size.domain.recommend.RecommendFixtures.top;
import static com.fitory.size.domain.recommend.RecommendFixtures.usualSize;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SizeSystem;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * 성질 테스트. 정확도가 아니라 계산이 말이 되는지를 본다.
 * 상품표와 옷은 고정한 난수로 만든다. 시드(SeedGenerator)의 상수도, 추천 규칙의 상수(핏 단계, 셔츠 보정)도 쓰지 않는다.
 * 옷의 실측은 핏으로 환산하지 않은 원래 값을 난수로 만들고, 결과가 실측을 따라 움직이는 방향만 본다.
 */
class RecommenderInvariantTest {

    private static final long SEED = 20261208L;
    private static final double EPS = 1e-9;

    private final Recommender recommender = new Recommender(RecommendationPolicy.defaults());

    // ---- 단조성 ----

    @Test
    void 기준_옷_한_벌의_실측이_커지면_추천_사이즈가_작아지지_않는다() {
        Random random = new Random(SEED);
        for (int t = 0; t < 200; t++) {
            RandomTable table = RandomTable.of(random);
            Fit fit = pick(random, Fit.values());
            SubType subType = pick(random, TOP_SUB_TYPES);
            double length = table.lengthAt(random.nextDouble() * (table.size() - 1));
            double previous = Double.NEGATIVE_INFINITY;
            for (double chest : table.chestSweep()) {
                double rank = rank(recommend(table, List.of(wornTop(1, subType, fit, chest, length))), table.labels());
                assertThat(rank).as("표 %d, 가슴 %.1f", t, chest).isGreaterThanOrEqualTo(previous);
                previous = rank;
            }
        }
    }

    @Test
    void 여러_벌_중_한_벌의_실측이_커지면_전체_위치가_내려가지_않는다() {
        Random random = new Random(SEED + 1);
        for (int t = 0; t < 500; t++) {
            RandomTable table = RandomTable.of(random);
            List<Candidate> before = threeGarments(random, table);
            int which = random.nextInt(3);
            double delta = round1(0.1 + random.nextDouble() * 2.9);
            List<Candidate> after = withChestChanged(before, which, delta);

            double p1 = recommend(table, before).ladder().position();
            double p2 = recommend(table, after).ladder().position();
            assertThat(p2).as("시도 %d, %d번째 옷 +%.1f", t, which, delta).isGreaterThanOrEqualTo(p1 - EPS);
        }
    }

    // ---- 연속성 ----

    @Test
    void 기준_옷_한_벌의_실측이_0_5cm_바뀌어도_두_사이즈_이상_튀지_않는다() {
        Random random = new Random(SEED + 2);
        for (int t = 0; t < 200; t++) {
            RandomTable table = RandomTable.of(random);
            double length = table.lengthAt(random.nextDouble() * (table.size() - 1));
            List<Double> sweep = table.chestSweep();
            for (int i = 0; i + 5 < sweep.size(); i++) {
                double a = rank(recommend(table, List.of(wornTop(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, sweep.get(i),
                        length))), table.labels());
                double b = rank(recommend(table, List.of(wornTop(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                        sweep.get(i + 5), length))), table.labels());
                assertThat(Math.abs(b - a)).as("표 %d, 가슴 %.1f → %.1f", t, sweep.get(i), sweep.get(i + 5))
                        .isLessThan(2.0);
            }
        }
    }

    @Test
    void 여러_벌_중_한_벌의_실측이_0_5cm_바뀌어도_두_사이즈_이상_튀지_않는다() {
        Random random = new Random(SEED + 3);
        for (int t = 0; t < 500; t++) {
            RandomTable table = RandomTable.of(random);
            List<Candidate> before = threeGarments(random, table);
            int which = random.nextInt(3);
            double delta = random.nextBoolean() ? 0.5 : -0.5;
            List<Candidate> after = withChestChanged(before, which, delta);

            double a = rank(recommend(table, before), table.labels());
            double b = rank(recommend(table, after), table.labels());
            assertThat(Math.abs(b - a)).as("시도 %d, %d번째 옷 %+.1f", t, which, delta).isLessThan(2.0);
        }
    }

    // ---- 평소 사이즈의 순서 ----

    /** 기준 데이터(V2__insert_size_reference_data.sql) 값을 그대로 옮겼다. V2를 바꾸면 여기도 바꾼다. */
    private static final SizeChartLookup REFERENCE_CHARTS = (system, label, item) -> {
        Map<String, double[]> rows = switch (system) {
            case KR_TOP_LETTER -> item == CHEST
                    ? Map.of("M", new double[] {85.0, 93.0}, "L", new double[] {93.0, 101.0},
                             "XL", new double[] {101.0, 108.0})
                    : Map.of();
            case KR_TOP_NUMBER -> item == CHEST ? topNumberRows() : Map.of();
            case KR_BOTTOM_LETTER -> switch (item) {
                case WAIST -> Map.of("M", new double[] {70.0, 80.0}, "L", new double[] {80.0, 90.0},
                                     "XL", new double[] {90.0, 99.0});
                case HIP -> Map.of("M", new double[] {90.8, 90.8}, "L", new double[] {95.1, 95.1},
                                   "XL", new double[] {99.9, 99.9});
                default -> Map.of();
            };
            case KR_BOTTOM_INCH -> Map.of(); // 인치는 표를 쓰지 않고 (라벨 + 1.75) × 2.54 ÷ 2로 바꾼다
        };
        double[] r = rows.get(label);
        return r == null
                ? Optional.empty()
                : Optional.of(new ChartRange(BigDecimal.valueOf(r[0]), BigDecimal.valueOf(r[1])));
    };

    /** 기준 데이터의 여유분(fit_eases) 값을 그대로 옮겼다. */
    private static final EaseLookup REFERENCE_EASES = (category, fit, item) -> {
        double[] byFit; // SLIM, REGULAR, SEMI_OVER, OVER 순서 = Fit 선언 순서
        if (category == Category.TOP && item == CHEST) {
            byFit = new double[] {6, 11, 20, 30};
        } else if (category == Category.BOTTOM && item == WAIST) {
            byFit = new double[] {0, 0, 0, 0};
        } else if (category == Category.BOTTOM && item == HIP) {
            byFit = new double[] {2.5, 4, 7, 10};
        } else {
            return Optional.empty();
        }
        return Optional.of(BigDecimal.valueOf(byFit[fit.ordinal()]));
    };

    private static final Map<SizeSystem, List<String>> LABELS = Map.of(
            SizeSystem.KR_TOP_LETTER, List.of("M", "L", "XL"),
            SizeSystem.KR_TOP_NUMBER, List.of("85", "90", "95", "100", "105", "110"),
            SizeSystem.KR_BOTTOM_LETTER, List.of("M", "L", "XL"),
            SizeSystem.KR_BOTTOM_INCH, List.of("28", "29", "30", "31", "32", "33", "34", "35", "36"));

    @Test
    void 평소_사이즈_라벨이_커지면_추천_사이즈가_작아지지_않는다() {
        UsualSizeConverter converter = new UsualSizeConverter(REFERENCE_CHARTS, REFERENCE_EASES);
        List<TargetProduct> tops = List.of(
                top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                        sizes("A", "B", "C", "D", "E").item(CHEST, 48, 50.5, 53, 55.5, 58).build()),
                top(SubType.SWEATSHIRT, Fit.SEMI_OVER,
                        sizes("A", "B", "C", "D").item(CHEST, 54, 57, 60, 63).build()),
                top(SubType.KNIT, Fit.SLIM,
                        sizes("A", "B", "C").item(CHEST, 47, 49, 52).build()));
        List<TargetProduct> bottoms = List.of(
                bottom(SubType.DENIM, Fit.REGULAR, Silhouette.STRAIGHT,
                        sizes("A", "B", "C", "D", "E").item(WAIST, 38, 40, 42, 44, 46)
                                .item(HIP, 48, 50, 52, 54, 56).build()),
                bottom(SubType.SLACKS, Fit.SLIM, Silhouette.TAPERED,
                        sizes("A", "B", "C").item(WAIST, 37, 39.5, 42).item(HIP, 46, 48.5, 51).build()),
                bottom(SubType.COTTON_PANTS, Fit.SEMI_OVER, Silhouette.STRAIGHT,
                        sizes("A", "B", "C", "D").item(WAIST, 39, 41, 43, 45).item(HIP, 52, 54, 56, 58).build()));

        for (SizeSystem system : SizeSystem.values()) {
            List<TargetProduct> products = system.category() == Category.TOP ? tops : bottoms;
            for (TargetProduct product : products) {
                List<String> productLabels = product.sizes().stream().map(SizeOption::sizeLabel).toList();
                for (Fit usualFit : Fit.values()) {
                    double previous = Double.NEGATIVE_INFINITY;
                    for (String label : LABELS.get(system)) {
                        Candidate usual = converter.toCandidate(system, label, product.category(), usualFit)
                                .orElseThrow(() -> new AssertionError(system + " " + label + " 변환 실패"));
                        double rank = rank(recommender.recommend(product, List.of(usual), Optional.empty()),
                                productLabels);
                        assertThat(rank).as("%s %s, 핏 %s, 상품 %s", system, label, usualFit, product.subType())
                                .isGreaterThanOrEqualTo(previous);
                        previous = rank;
                    }
                }
            }
        }
    }

    // ---- 가중치 순서 ----

    @Test
    void 같은_세부_유형의_레귤러_구매_한_벌이_평소_사이즈보다_결과를_더_끌어당긴다() {
        TargetProduct product = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                sizes("A", "B", "C", "D").item(CHEST, 50, 52, 54, 56).build());
        Random random = new Random(SEED + 4);
        for (int t = 0; t < 300; t++) {
            double garmentPosition = round1(random.nextDouble() * 3.0);
            double usualPosition = round1(random.nextDouble() * 3.0);
            if (Math.abs(garmentPosition - usualPosition) < 0.1) {
                continue;
            }
            Candidate bought = garment(1, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, cm(CHEST, 50 + 2 * garmentPosition));
            Candidate usual = usualSize("L", Fit.REGULAR, cm(CHEST, 50 + 2 * usualPosition));

            double position = recommender.recommend(product, List.of(bought, usual), Optional.empty())
                    .ladder().position();
            assertThat(Math.abs(position - garmentPosition))
                    .as("구매 %.1f, 평소 %.1f → 전체 %.3f", garmentPosition, usualPosition, position)
                    .isLessThan(Math.abs(position - usualPosition));
        }
    }

    // ---- 도우미 ----

    /** TOO_LARGE −1, RECOMMENDED 번호, CLOSE 작은 쪽 번호 + 0.5, TOO_SMALL 사이즈 수. */
    private static double rank(RecommendationResult r, List<String> labels) {
        return switch (r.status()) {
            case TOO_LARGE -> -1;
            case TOO_SMALL -> labels.size();
            case RECOMMENDED -> labels.indexOf(r.sizes().getFirst());
            case CLOSE -> labels.indexOf(r.sizes().getFirst()) + 0.5;
            default -> throw new AssertionError("사다리 판정이 아닌 결과: " + r.status());
        };
    }

    private RecommendationResult recommend(RandomTable table, List<Candidate> candidates) {
        return recommender.recommend(table.product(), candidates, Optional.empty());
    }

    private static final List<SubType> TOP_SUB_TYPES = java.util.Arrays.stream(SubType.values())
            .filter(s -> s.category() == Category.TOP).toList();

    private static <T> T pick(Random random, T[] values) {
        return values[random.nextInt(values.length)];
    }

    private static <T> T pick(Random random, List<T> values) {
        return values.get(random.nextInt(values.size()));
    }

    /** 가슴과 총장을 잰 상의 한 벌. 실측은 그 옷의 핏 그대로의 값이다(환산하지 않는다). */
    private static Candidate wornTop(long id, SubType subType, Fit fit, double chest, double length) {
        return garment(id, subType, fit, cm(CHEST, round1(chest), TOTAL_LENGTH, round1(length)));
    }

    /**
     * 기준 옷 3벌. 위치는 사다리 한 칸 반 아래부터 반 칸 위까지(사다리 밖 포함), 핏 4종, 상의 세부 유형 6종을 섞는다.
     * 가슴에는 옷마다 다른 여유(0~12cm)를 더한다. 이 여유는 규칙의 핏 단계와 상관없는 난수다.
     */
    private static List<Candidate> threeGarments(Random random, RandomTable table) {
        List<Candidate> out = new ArrayList<>();
        for (int g = 0; g < 3; g++) {
            double p = -1.5 + random.nextDouble() * (table.size() + 1.0);
            double looseness = random.nextDouble() * 12;
            out.add(wornTop(g + 1, pick(random, TOP_SUB_TYPES), pick(random, Fit.values()),
                    table.chestAt(p) + looseness, table.lengthAt(p)));
        }
        return out;
    }

    private static List<Candidate> withChestChanged(List<Candidate> garments, int which, double deltaCm) {
        List<Candidate> out = new ArrayList<>(garments);
        Candidate c = out.get(which);
        Map<MeasurementItem, BigDecimal> m = new EnumMap<>(c.measurements());
        m.put(CHEST, m.get(CHEST).add(BigDecimal.valueOf(deltaCm)));
        out.set(which, new Candidate(c.name(), c.garmentId(), c.usualSize(), c.sourceCategory(), c.subType(),
                c.fit(), c.fitFeedback(), c.shoulderType(), c.silhouette(), m));
        return out;
    }

    private static Map<String, double[]> topNumberRows() {
        Map<String, double[]> rows = new HashMap<>();
        for (int label = 85; label <= 110; label += 5) {
            rows.put(String.valueOf(label), new double[] {label - 2.5, label + 2.5});
        }
        return rows;
    }

    private static double round1(double cm) {
        return Math.round(cm * 10) / 10.0;
    }

    /** 레귤러 반팔티 상품. 사이즈 4~6개, 가슴 칸 1~4cm, 총장 칸 1~3cm로 고르지 않게 만든다. */
    private record RandomTable(TargetProduct product, List<String> labels, double[] chest, double[] length) {

        static RandomTable of(Random random) {
            int n = 4 + random.nextInt(3);
            String[] labels = new String[n];
            double[] chest = new double[n];
            double[] length = new double[n];
            double c = 45 + random.nextInt(6);
            double l = 64 + random.nextInt(6);
            for (int i = 0; i < n; i++) {
                labels[i] = "T" + i;
                chest[i] = c;
                length[i] = l;
                c = round1(c + 1.0 + random.nextDouble() * 3.0);
                l = round1(l + 1.0 + random.nextDouble() * 2.0);
            }
            TargetProduct product = top(SubType.SHORT_SLEEVE_TEE, Fit.REGULAR,
                    sizes(labels).item(CHEST, chest).item(TOTAL_LENGTH, length).build());
            return new RandomTable(product, List.of(labels), chest, length);
        }

        int size() {
            return labels.size();
        }

        /** 표 아래 15cm부터 위 15cm까지 0.1cm 간격. 핏이 넓은 옷도 사다리 안팎을 지나가도록 넓게 잡는다. */
        List<Double> chestSweep() {
            List<Double> out = new ArrayList<>();
            for (double cm = chest[0] - 15; cm <= chest[chest.length - 1] + 15 + EPS; cm = round1(cm + 0.1)) {
                out.add(cm);
            }
            return out;
        }

        /** 위치 p(소수 가능)의 가슴. 표 밖은 끝 칸 간격으로 잇는다. */
        double chestAt(double p) {
            return interpolate(chest, p);
        }

        double lengthAt(double p) {
            return interpolate(length, p);
        }

        private static double interpolate(double[] values, double p) {
            int n = values.length;
            int i = (int) Math.max(0, Math.min(n - 2, Math.floor(p)));
            return values[i] + (values[i + 1] - values[i]) * (p - i);
        }
    }
}
