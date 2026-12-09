package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.HIP;
import static com.fitory.size.domain.MeasurementItem.SHOULDER;
import static com.fitory.size.domain.MeasurementItem.SLEEVE;
import static com.fitory.size.domain.MeasurementItem.THIGH;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.MeasurementItem.WAIST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SizeSystem;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * 정답 라벨 없는 테스트. 정답 사이즈를 정하지 않고, 규칙이 스스로 주장하는 관계를 상품 쪽에 적용했을 때
 * 모든 종류의 후보(세부 유형, 핏, 어깨 유형, 평소 사이즈 표기·핏)에서 결과가 그 관계대로 움직이는지 본다.
 * 관계의 크기는 설정(RecommendationPolicy)에서 읽는다. 크기가 맞는지는 이 테스트가 말하지 않는다.
 */
class RecommenderMetamorphicTest {

    private static final long SEED = 20261209L;
    private static final double EPS = 1e-9;

    private final RecommendationPolicy policy = RecommendationPolicy.defaults();
    private final Recommender recommender = new Recommender(policy);

    // ---- 셔츠 변형 ----

    /**
     * 앞이 막힌 상의 P와, 가슴만 셔츠 보정값만큼 큰 셔츠 P'. 규칙은 "셔츠는 같은 핏이어도 가슴이 그만큼 크다"고
     * 주장하므로, 어떤 후보로 보든 P와 P'의 위치가 같아야 한다. 가슴만 있는 표를 써서 세부 유형 차이로 빠지는
     * 부위(총장·소매)의 영향을 떼어 낸다.
     */
    @Test
    void 셔츠_보정만큼_가슴이_큰_셔츠는_모든_후보에서_앞이_막힌_상의와_같은_위치다() {
        double shirt = policy.shirtChestCm();
        double[] chest = {48, 50.5, 53, 55.5, 58};
        int checked = 0;
        for (SubType closed : topSubTypes()) {
            if (closed == SubType.SHIRT) {
                continue;
            }
            for (Fit productFit : Fit.values()) {
                TargetProduct p = top(closed, productFit, ShoulderType.NORMAL, chestTable(chest, 0));
                TargetProduct pShirt = top(SubType.SHIRT, productFit, ShoulderType.NORMAL, chestTable(chest, shirt));
                for (Candidate c : topCandidates(new Random(SEED))) {
                    double a = position(p, c);
                    double b = position(pShirt, c);
                    assertThat(b).as("%s %s → %s / 셔츠", describe(c), c.measurements(), closed)
                            .isCloseTo(a, within(1e-6));
                    checked++;
                }
            }
        }
        assertThat(checked).isGreaterThan(1000);
    }

    // ---- 핏 변형 ----

    /**
     * 핏 F인 상품 P와, 둘레 부위가 F → G 핏 단계만큼 넓은 핏 G 상품 P'. 규칙은 "핏 차이 = 둘레 차이"라고 주장하므로
     * 어떤 후보로 보든 위치가 같아야 한다. 상의는 가슴, 바지는 허벅지·엉덩이(허리는 핏과 무관).
     */
    @Test
    void 핏_단계만큼_둘레가_다른_상품은_모든_후보에서_같은_위치다() {
        int checked = 0;
        double[] chest = {48, 50.5, 53, 55.5, 58};
        for (Fit f : Fit.values()) {
            for (Fit g : Fit.values()) {
                TargetProduct p = top(SubType.KNIT, f, ShoulderType.NORMAL, chestTable(chest, 0));
                TargetProduct q = top(SubType.KNIT, g, ShoulderType.NORMAL,
                        chestTable(chest, cumulative(CHEST, g) - cumulative(CHEST, f)));
                for (Candidate c : topCandidates(new Random(SEED + 1))) {
                    assertThat(position(q, c)).as("%s: %s → %s", describe(c), f, g)
                            .isCloseTo(position(p, c), within(1e-6));
                    checked++;
                }
                TargetProduct bp = bottomTable(f, 0, 0);
                TargetProduct bq = bottomTable(g, cumulative(THIGH, g) - cumulative(THIGH, f),
                        cumulative(HIP, g) - cumulative(HIP, f));
                for (Candidate c : bottomCandidates(new Random(SEED + 2))) {
                    assertThat(position(bq, c)).as("%s: %s → %s", describe(c), f, g)
                            .isCloseTo(position(bp, c), within(1e-6));
                    checked++;
                }
            }
        }
        assertThat(checked).isGreaterThan(1000);
    }

    // ---- 부위 빼기는 남은 부위만으로 잰 것과 같다 ----

    /**
     * 세부 유형·드롭숄더·핏 차이로 부위를 뺀 결과는, 그 부위를 처음부터 재지 않은 옷의 결과와 같아야 한다.
     * 빠진 부위의 값이 아무리 커도 결과가 움직이지 않는다는 뜻이다.
     */
    @Test
    void 빠진_부위의_값은_결과를_움직이지_않는다() {
        Random random = new Random(SEED + 3);
        int checked = 0;
        for (int t = 0; t < 400; t++) {
            SubType cSub = pick(random, topSubTypes());
            SubType pSub = pick(random, topSubTypes());
            Fit cFit = pick(random, Arrays.asList(Fit.values()));
            Fit pFit = pick(random, Arrays.asList(Fit.values()));
            ShoulderType cSh = random.nextBoolean() ? ShoulderType.DROP : ShoulderType.NORMAL;
            ShoulderType pSh = random.nextBoolean() ? ShoulderType.DROP : ShoulderType.NORMAL;
            TargetProduct p = new TargetProduct(Category.TOP, pSub, pFit, pSh, null, fourItemTable());
            Map<MeasurementItem, BigDecimal> m = new EnumMap<>(MeasurementItem.class);
            m.put(TOTAL_LENGTH, cm(60 + random.nextDouble() * 20));
            m.put(SHOULDER, cm(40 + random.nextDouble() * 20));
            m.put(CHEST, cm(45 + random.nextDouble() * 20));
            m.put(SLEEVE, cm(15 + random.nextDouble() * 50));
            Candidate c = new Candidate("옷", 1L, false, cSub, cFit, cSh, null, m);

            var excluded = CandidateAdjuster.excludedItems(c, p);
            Map<MeasurementItem, BigDecimal> pushed = new EnumMap<>(m);
            for (MeasurementItem item : excluded) {
                pushed.put(item, pushed.get(item).add(BigDecimal.valueOf(500)));
            }
            Candidate far = new Candidate("옷", 1L, false, cSub, cFit, cSh, null, pushed);
            assertThat(position(p, far)).as("%s/%s/%s → %s/%s/%s, 뺀 부위 %s", cSub, cFit, cSh, pSub, pFit, pSh, excluded)
                    .isCloseTo(position(p, c), within(1e-9));
            checked++;
        }
        assertThat(checked).isEqualTo(400);
    }

    // ---- 도우미 ----

    private double position(TargetProduct p, Candidate c) {
        RecommendationResult r = recommender.recommend(p, List.of(c), Optional.empty());
        assertThat(r.ladder()).as("%s는 사다리 결과가 있어야 한다", describe(c)).isNotNull();
        return r.ladder().position();
    }

    /** 슬림에서 이 핏까지 쌓은 둘레(설정값). */
    private double cumulative(MeasurementItem item, Fit fit) {
        List<Double> steps = policy.fitSteps().forItem(item);
        double sum = 0;
        for (int i = 0; i < fit.ordinal(); i++) {
            sum += steps.get(i);
        }
        return sum;
    }

    private static List<SubType> topSubTypes() {
        return Arrays.stream(SubType.values()).filter(s -> s.category() == Category.TOP).toList();
    }

    private static <T> T pick(Random random, List<T> values) {
        return values.get(random.nextInt(values.size()));
    }

    private static BigDecimal cm(double value) {
        return BigDecimal.valueOf(Math.round(value * 10) / 10.0);
    }

    private static TargetProduct top(SubType subType, Fit fit, ShoulderType shoulder, List<SizeOption> sizes) {
        return new TargetProduct(Category.TOP, subType, fit, shoulder, null, sizes);
    }

    private static List<SizeOption> chestTable(double[] chest, double shift) {
        List<SizeOption> out = new ArrayList<>();
        for (int i = 0; i < chest.length; i++) {
            out.add(new SizeOption(i + 1, "T" + i, Map.of(CHEST, BigDecimal.valueOf(chest[i] + shift))));
        }
        return out;
    }

    private static List<SizeOption> fourItemTable() {
        List<SizeOption> out = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            out.add(new SizeOption(i + 1, "T" + i, Map.of(
                    TOTAL_LENGTH, BigDecimal.valueOf(66 + 2 * i), SHOULDER, BigDecimal.valueOf(44 + 1.5 * i),
                    CHEST, BigDecimal.valueOf(48 + 2.5 * i), SLEEVE, BigDecimal.valueOf(58 + i))));
        }
        return out;
    }

    private static TargetProduct bottomTable(Fit fit, double thighShift, double hipShift) {
        List<SizeOption> out = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            out.add(new SizeOption(i + 1, "B" + i, Map.of(
                    WAIST, BigDecimal.valueOf(37 + 2.5 * i),
                    THIGH, BigDecimal.valueOf(29 + 1.5 * i + thighShift),
                    HIP, BigDecimal.valueOf(47 + 2 * i + hipShift))));
        }
        return new TargetProduct(Category.BOTTOM, SubType.DENIM, fit, null, Silhouette.STRAIGHT, out);
    }

    /**
     * 상의 후보 전부: 세부 유형 6종 × 핏 4종(+빈 값) × 어깨 2종의 기준 옷(가슴은 표 안팎에서 난수),
     * 그리고 평소 사이즈 표기 2종 × 라벨 × 핏. 평소 사이즈는 UsualSizeConverter로 만든다(표와 여유분은 임의 값).
     */
    private static List<Candidate> topCandidates(Random random) {
        List<Candidate> out = new ArrayList<>();
        List<Fit> fits = new ArrayList<>(Arrays.asList(Fit.values()));
        fits.add(null);
        for (SubType s : topSubTypes()) {
            for (Fit f : fits) {
                for (ShoulderType t : ShoulderType.values()) {
                    out.add(new Candidate("옷", 1L, false, s, f, t, null, Map.of(CHEST, cm(40 + random.nextDouble() * 30))));
                }
            }
        }
        UsualSizeConverter converter = new UsualSizeConverter(
                (system, label, item) -> Optional.of(new ChartRange(BigDecimal.valueOf(Integer.parseInt(label) - 3),
                        BigDecimal.valueOf(Integer.parseInt(label) + 3))),
                (category, fit, item) -> Optional.of(BigDecimal.valueOf(4 + 7 * fit.ordinal())));
        for (SizeSystem system : List.of(SizeSystem.KR_TOP_LETTER, SizeSystem.KR_TOP_NUMBER)) {
            for (String label : List.of("88", "96", "104")) {
                for (Fit f : fits) {
                    converter.toCandidate(system, label, Category.TOP, f).ifPresent(out::add);
                }
            }
        }
        return out;
    }

    private static List<Candidate> bottomCandidates(Random random) {
        List<Candidate> out = new ArrayList<>();
        List<Fit> fits = new ArrayList<>(Arrays.asList(Fit.values()));
        fits.add(null);
        for (SubType s : List.of(SubType.DENIM, SubType.SLACKS, SubType.COTTON_PANTS, SubType.TRAINING_PANTS)) {
            for (Fit f : fits) {
                for (Silhouette sil : List.of(Silhouette.STRAIGHT, Silhouette.TAPERED)) {
                    out.add(new Candidate("바지", 1L, false, s, f, null, sil, Map.of(
                            WAIST, cm(34 + random.nextDouble() * 16),
                            THIGH, cm(26 + random.nextDouble() * 14),
                            HIP, cm(44 + random.nextDouble() * 16))));
                }
            }
        }
        UsualSizeConverter converter = new UsualSizeConverter(
                (system, label, item) -> Optional.of(new ChartRange(BigDecimal.valueOf(item == WAIST ? 76 : 94),
                        BigDecimal.valueOf(item == WAIST ? 84 : 94))),
                (category, fit, item) -> Optional.of(BigDecimal.valueOf(item == HIP ? 3 + 3 * fit.ordinal() : 0)));
        for (Fit f : fits) {
            converter.toCandidate(SizeSystem.KR_BOTTOM_LETTER, "L", Category.BOTTOM, f).ifPresent(out::add);
            converter.toCandidate(SizeSystem.KR_BOTTOM_INCH, "32", Category.BOTTOM, f).ifPresent(out::add);
        }
        return out;
    }

    private static String describe(Candidate c) {
        return (c.usualSize() ? c.name() : String.valueOf(c.subType())) + "/" + c.fit() + "/" + c.shoulderType();
    }
}
