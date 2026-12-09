package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.HEM;
import static com.fitory.size.domain.MeasurementItem.HIP;
import static com.fitory.size.domain.MeasurementItem.RISE;
import static com.fitory.size.domain.MeasurementItem.SHOULDER;
import static com.fitory.size.domain.MeasurementItem.SLEEVE;
import static com.fitory.size.domain.MeasurementItem.THIGH;
import static com.fitory.size.domain.MeasurementItem.TOTAL_LENGTH;
import static com.fitory.size.domain.MeasurementItem.WAIST;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/**
 * 규칙 적용 범위 표. 기준 옷과 상품 사이에서 속성(세부 유형, 핏, 어깨 유형, 실루엣, 평소 사이즈)이 다를 때
 * 각 부위가 "보정 / 제외 / 그대로" 중 무엇이 되는지를 아래 RULES 한 곳에 적고, 가능한 모든 조합을 돌려
 * CandidateAdjuster가 표와 같은지 본다. 어느 규칙이든 바뀌거나 하나만 되돌려지면 이 테스트가 깨진다.
 * 표에 없는 칸은 "그대로"이고, 그대로인 칸 중 실제로 어긋날 수 있는 것은 README 한계에 적는다.
 *
 * 보정값의 크기는 보지 않는다(값이 바뀌었는지만 본다). 그래서 규칙 상수를 쓰지 않는다.
 */
class RuleCoverageTableTest {

    enum Effect { KEPT, ADJUSTED, EXCLUDED }

    /** 한 쌍(기준 옷, 상품). */
    record Pair(Candidate candidate, TargetProduct product) {
        Category category() { return product.category(); }
        SubType cSub() { return candidate.subType(); }
        SubType pSub() { return product.subType(); }
        Fit cFit() { return candidate.fit() == null ? Fit.REGULAR : candidate.fit(); }
        Fit pFit() { return product.fit() == null ? Fit.REGULAR : product.fit(); }
        boolean onlyOne(Predicate<Pair> c, Predicate<Pair> p) { return c.test(this) != p.test(this); }
    }

    record Rule(String name, Predicate<Pair> when, Effect effect, List<MeasurementItem> items) {}

    private static boolean isTop(Pair x) { return x.category() == Category.TOP; }

    /** README "비교에서 빼는 항목", "핏 맞추기", 셔츠 보정과 같은 내용이다. 규칙을 바꾸면 여기와 README를 같이 바꾼다. */
    static final List<Rule> RULES = List.of(
            // 제외
            new Rule("둘 중 하나만 드롭숄더", x -> x.onlyOne(
                    y -> y.candidate().shoulderType() == ShoulderType.DROP,
                    y -> y.product().shoulderType() == ShoulderType.DROP),
                    Effect.EXCLUDED, List.of(SHOULDER)),
            new Rule("상의에서 둘 중 하나만 드롭숄더", x -> isTop(x) && x.onlyOne(
                    y -> y.candidate().shoulderType() == ShoulderType.DROP,
                    y -> y.product().shoulderType() == ShoulderType.DROP),
                    Effect.EXCLUDED, List.of(SLEEVE)),
            new Rule("상의 세부 유형이 다름", x -> isTop(x) && x.cSub() != null && x.pSub() != null
                    && x.cSub() != x.pSub(), Effect.EXCLUDED, List.of(TOTAL_LENGTH, SLEEVE)),
            new Rule("상의 핏이 다름", x -> isTop(x) && x.cFit() != x.pFit(), Effect.EXCLUDED, List.of(SHOULDER)),
            new Rule("바지 핏이 다름", x -> x.category() == Category.BOTTOM && x.cFit() != x.pFit(),
                    Effect.EXCLUDED, List.of(HEM)),
            new Rule("실루엣이 다름", x -> x.candidate().silhouette() != null && x.product().silhouette() != null
                    && x.candidate().silhouette() != x.product().silhouette(), Effect.EXCLUDED, List.of(HEM)),
            new Rule("둘 중 하나만 벌룬", x -> x.onlyOne(y -> y.candidate().silhouette() == Silhouette.BALLOON,
                    y -> y.product().silhouette() == Silhouette.BALLOON), Effect.EXCLUDED, List.of(THIGH, HIP)),
            new Rule("둘 중 하나만 반바지", x -> x.onlyOne(y -> y.cSub() == SubType.SHORTS,
                    y -> y.pSub() == SubType.SHORTS), Effect.EXCLUDED, List.of(TOTAL_LENGTH, HEM)),
            new Rule("둘 중 하나만 반팔티", x -> x.onlyOne(y -> y.cSub() == SubType.SHORT_SLEEVE_TEE,
                    y -> y.pSub() == SubType.SHORT_SLEEVE_TEE), Effect.EXCLUDED, List.of(SLEEVE)),
            new Rule("둘 중 하나만 코트", x -> x.onlyOne(y -> y.cSub() == SubType.COAT,
                    y -> y.pSub() == SubType.COAT), Effect.EXCLUDED, List.of(TOTAL_LENGTH)),
            // 보정
            new Rule("상의·아우터 핏이 다름", x -> x.category() != Category.BOTTOM && x.cFit() != x.pFit(),
                    Effect.ADJUSTED, List.of(CHEST)),
            new Rule("바지 핏이 다름", x -> x.category() == Category.BOTTOM && x.cFit() != x.pFit(),
                    Effect.ADJUSTED, List.of(THIGH, HIP)),
            // 평소 사이즈 가상 옷은 앞이 막힌 상의로 본다
            new Rule("상의에서 둘 중 하나만 셔츠", x -> isTop(x) && x.pSub() != null
                    && (x.cSub() != null || x.candidate().usualSize())
                    && ((x.cSub() == SubType.SHIRT) != (x.pSub() == SubType.SHIRT)),
                    Effect.ADJUSTED, List.of(CHEST)));

    private static final Map<Category, List<MeasurementItem>> ITEMS = Map.of(
            Category.TOP, List.of(TOTAL_LENGTH, SHOULDER, CHEST, SLEEVE),
            Category.OUTER, List.of(TOTAL_LENGTH, SHOULDER, CHEST, SLEEVE),
            Category.BOTTOM, List.of(TOTAL_LENGTH, WAIST, HIP, THIGH, RISE, HEM));

    private final CandidateAdjuster adjuster = new CandidateAdjuster(RecommendationPolicy.defaults());

    @Test
    void 모든_속성_조합에서_부위별_처리가_표와_같다() {
        int checked = 0;
        List<String> mismatches = new ArrayList<>();
        for (Category category : Category.values()) {
            List<Candidate> candidates = candidates(category);
            List<TargetProduct> products = products(category);
            for (Candidate c : candidates) {
                for (TargetProduct p : products) {
                    Pair pair = new Pair(c, p);
                    Map<MeasurementItem, Double> values = adjuster.adjust(c, p).values();
                    for (MeasurementItem item : c.measurements().keySet()) {
                        Effect expected = expected(pair, item);
                        Effect actual = !values.containsKey(item) ? Effect.EXCLUDED
                                : values.get(item) != c.measurements().get(item).doubleValue() ? Effect.ADJUSTED
                                : Effect.KEPT;
                        checked++;
                        if (expected != actual) {
                            mismatches.add("%s %s → %s %s: 표 %s, 실제 %s".formatted(describe(c), item,
                                    p.subType(), p.fit() + "/" + p.shoulderType() + "/" + p.silhouette(), expected,
                                    actual));
                        }
                    }
                }
            }
        }
        assertThat(mismatches).as("확인한 칸 %d개", checked).isEmpty();
        assertThat(checked).isGreaterThan(10_000);
    }

    /** 제외가 보정보다 먼저다. 제외된 부위는 보정할 값이 없다. */
    private static Effect expected(Pair pair, MeasurementItem item) {
        boolean excluded = RULES.stream().anyMatch(r -> r.effect() == Effect.EXCLUDED && r.items().contains(item)
                && r.when().test(pair));
        if (excluded) {
            return Effect.EXCLUDED;
        }
        boolean adjusted = RULES.stream().anyMatch(r -> r.effect() == Effect.ADJUSTED && r.items().contains(item)
                && r.when().test(pair));
        return adjusted ? Effect.ADJUSTED : Effect.KEPT;
    }

    // ---- 조합 만들기: 세부 유형 × 핏(빈 값 포함) × 어깨 유형 × 실루엣, 그리고 평소 사이즈 ----

    private static List<Fit> fits() {
        List<Fit> out = new ArrayList<>(List.of(Fit.values()));
        out.add(null);
        return out;
    }

    private static List<SubType> subTypes(Category category) {
        return java.util.Arrays.stream(SubType.values()).filter(s -> s.category() == category).toList();
    }

    private static Map<MeasurementItem, BigDecimal> all(Category category) {
        Map<MeasurementItem, BigDecimal> m = new EnumMap<>(MeasurementItem.class);
        double v = 30;
        for (MeasurementItem item : ITEMS.get(category)) {
            m.put(item, BigDecimal.valueOf(v));
            v += 7;
        }
        return m;
    }

    private static List<Candidate> candidates(Category category) {
        List<Candidate> out = new ArrayList<>();
        for (SubType s : subTypes(category)) {
            for (Fit f : fits()) {
                if (category == Category.BOTTOM) {
                    for (Silhouette sil : Silhouette.values()) {
                        out.add(new Candidate("옷", 1L, false, s, f, null, sil, all(category)));
                    }
                } else {
                    for (ShoulderType t : ShoulderType.values()) {
                        out.add(new Candidate("옷", 1L, false, s, f, t, null, all(category)));
                    }
                }
            }
        }
        if (category == Category.TOP) {
            for (Fit f : fits()) {
                out.add(new Candidate("평소 사이즈", null, true, Category.TOP, null, f, null, null, null,
                        Map.of(CHEST, BigDecimal.valueOf(54))));
            }
        }
        if (category == Category.BOTTOM) {
            for (Fit f : fits()) {
                out.add(new Candidate("평소 사이즈", null, true, Category.BOTTOM, null, f, null, null, null,
                        Map.of(WAIST, BigDecimal.valueOf(42), HIP, BigDecimal.valueOf(50))));
            }
        }
        return out;
    }

    private static List<TargetProduct> products(Category category) {
        List<SizeOption> sizes = List.of(new SizeOption(1, "M", all(category)), new SizeOption(2, "L", all(category)));
        List<TargetProduct> out = new ArrayList<>();
        for (SubType s : subTypes(category)) {
            for (Fit f : fits()) {
                if (category == Category.BOTTOM) {
                    for (Silhouette sil : Silhouette.values()) {
                        out.add(new TargetProduct(category, s, f, null, sil, sizes));
                    }
                } else {
                    for (ShoulderType t : ShoulderType.values()) {
                        out.add(new TargetProduct(category, s, f, t, null, sizes));
                    }
                }
            }
        }
        return out;
    }

    private static String describe(Candidate c) {
        return (c.usualSize() ? "평소 사이즈" : String.valueOf(c.subType())) + "/" + c.fit() + "/" + c.shoulderType()
                + "/" + c.silhouette();
    }
}
