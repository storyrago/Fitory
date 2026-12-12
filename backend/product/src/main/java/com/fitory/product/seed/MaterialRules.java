package com.fitory.product.seed;

import static com.fitory.product.domain.Fiber.ACRYLIC;
import static com.fitory.product.domain.Fiber.CASHMERE;
import static com.fitory.product.domain.Fiber.COTTON;
import static com.fitory.product.domain.Fiber.LINEN;
import static com.fitory.product.domain.Fiber.NYLON;
import static com.fitory.product.domain.Fiber.POLYESTER;
import static com.fitory.product.domain.Fiber.POLYURETHANE;
import static com.fitory.product.domain.Fiber.WOOL;
import static com.fitory.product.domain.Season.FALL;
import static com.fitory.product.domain.Season.SPRING;
import static com.fitory.product.domain.Season.SUMMER;
import static com.fitory.product.domain.Season.WINTER;
import static com.fitory.product.domain.Sheerness.SHEER;
import static com.fitory.product.domain.Sheerness.SLIGHT;
import static com.fitory.product.domain.Stretch.GOOD;
import static com.fitory.product.domain.Thickness.MEDIUM;
import static com.fitory.product.domain.Thickness.THICK;
import static com.fitory.product.domain.Thickness.THIN;

import com.fitory.product.domain.Fiber;
import com.fitory.product.domain.Season;
import com.fitory.product.domain.Sheerness;
import com.fitory.product.domain.Stretch;
import com.fitory.product.domain.Thickness;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 세부 유형별 시드 소재 규칙. 흔히 쓰는 혼용과 계절을 골라 둔 시연용 값이고 실제 상품을 조사한 값이 아니다.
 * liningPercent는 아우터만 있고(안감 있는 상품의 비율), 그 밖은 null이다.
 */
final class MaterialRules {

    record Rule(List<Map<Fiber, Integer>> blends, List<Thickness> thickness, List<Sheerness> sheerness,
                List<Stretch> stretch, Integer liningPercent, Set<Season> seasons) {}

    private static final Set<Season> ALL_SEASONS = Set.of(SPRING, SUMMER, FALL, WINTER);
    private static final List<Map<Fiber, Integer>> TEE = List.of(
            Map.of(COTTON, 100), Map.of(COTTON, 60, POLYESTER, 40), Map.of(COTTON, 95, POLYURETHANE, 5));
    private static final List<Map<Fiber, Integer>> SWEAT = List.of(Map.of(COTTON, 100), Map.of(COTTON, 80, POLYESTER, 20));

    private static final Map<String, Rule> RULES = Map.ofEntries(
            Map.entry("SHORT_SLEEVE_TEE", new Rule(TEE, List.of(THIN, MEDIUM), List.of(Sheerness.NONE, SLIGHT),
                    List.of(Stretch.SLIGHT, GOOD), null, Set.of(SPRING, SUMMER))),
            Map.entry("LONG_SLEEVE_TEE", new Rule(TEE, List.of(THIN, MEDIUM), List.of(Sheerness.NONE, SLIGHT),
                    List.of(Stretch.SLIGHT, GOOD), null, Set.of(SPRING, FALL))),
            Map.entry("SHIRT", new Rule(List.of(Map.of(COTTON, 100), Map.of(COTTON, 60, POLYESTER, 40),
                    Map.of(LINEN, 55, COTTON, 45)), List.of(THIN, MEDIUM), List.of(Sheerness.NONE, SLIGHT, SHEER),
                    List.of(Stretch.NONE, Stretch.SLIGHT), null, Set.of(SPRING, FALL))),
            Map.entry("SWEATSHIRT", new Rule(SWEAT, List.of(MEDIUM, THICK), List.of(Sheerness.NONE),
                    List.of(Stretch.SLIGHT), null, Set.of(SPRING, FALL, WINTER))),
            Map.entry("HOODIE", new Rule(SWEAT, List.of(MEDIUM, THICK), List.of(Sheerness.NONE),
                    List.of(Stretch.SLIGHT), null, Set.of(SPRING, FALL, WINTER))),
            Map.entry("KNIT", new Rule(List.of(Map.of(WOOL, 50, ACRYLIC, 50), Map.of(WOOL, 100),
                    Map.of(ACRYLIC, 70, NYLON, 30), Map.of(WOOL, 90, CASHMERE, 10)), List.of(MEDIUM, THICK),
                    List.of(Sheerness.NONE, SLIGHT), List.of(Stretch.SLIGHT, GOOD), null, Set.of(FALL, WINTER))),
            Map.entry("JACKET", new Rule(List.of(Map.of(POLYESTER, 100), Map.of(COTTON, 100),
                    Map.of(WOOL, 60, POLYESTER, 40)), List.of(MEDIUM), List.of(Sheerness.NONE),
                    List.of(Stretch.NONE, Stretch.SLIGHT), 60, Set.of(SPRING, FALL))),
            Map.entry("COAT", new Rule(List.of(Map.of(WOOL, 80, NYLON, 20), Map.of(WOOL, 60, POLYESTER, 40),
                    Map.of(WOOL, 90, CASHMERE, 10)), List.of(THICK), List.of(Sheerness.NONE),
                    List.of(Stretch.NONE), 80, Set.of(FALL, WINTER))),
            Map.entry("PADDING", new Rule(List.of(Map.of(NYLON, 100), Map.of(POLYESTER, 100)), List.of(THICK),
                    List.of(Sheerness.NONE), List.of(Stretch.NONE), 100, Set.of(WINTER))),
            Map.entry("JUMPER", new Rule(List.of(Map.of(POLYESTER, 100), Map.of(NYLON, 100), Map.of(COTTON, 100)),
                    List.of(MEDIUM, THICK), List.of(Sheerness.NONE), List.of(Stretch.NONE, Stretch.SLIGHT), 70,
                    Set.of(FALL, WINTER))),
            Map.entry("CARDIGAN", new Rule(List.of(Map.of(WOOL, 50, ACRYLIC, 50), Map.of(COTTON, 100),
                    Map.of(ACRYLIC, 100)), List.of(THIN, MEDIUM), List.of(Sheerness.NONE, SLIGHT),
                    List.of(Stretch.SLIGHT, GOOD), 0, Set.of(SPRING, FALL))),
            Map.entry("VEST", new Rule(List.of(Map.of(POLYESTER, 100), Map.of(NYLON, 100),
                    Map.of(WOOL, 50, ACRYLIC, 50)), List.of(MEDIUM), List.of(Sheerness.NONE),
                    List.of(Stretch.NONE, Stretch.SLIGHT), 30, Set.of(FALL, WINTER))),
            Map.entry("DENIM", new Rule(List.of(Map.of(COTTON, 100), Map.of(COTTON, 98, POLYURETHANE, 2),
                    Map.of(COTTON, 90, POLYESTER, 8, POLYURETHANE, 2)), List.of(MEDIUM, THICK),
                    List.of(Sheerness.NONE), List.of(Stretch.NONE, Stretch.SLIGHT, GOOD), null, ALL_SEASONS)),
            Map.entry("SLACKS", new Rule(List.of(Map.of(POLYESTER, 100), Map.of(WOOL, 60, POLYESTER, 40),
                    Map.of(POLYESTER, 95, POLYURETHANE, 5)), List.of(THIN, MEDIUM), List.of(Sheerness.NONE, SLIGHT),
                    List.of(Stretch.NONE, Stretch.SLIGHT, GOOD), null, ALL_SEASONS)),
            Map.entry("COTTON_PANTS", new Rule(List.of(Map.of(COTTON, 100), Map.of(COTTON, 97, POLYURETHANE, 3)),
                    List.of(MEDIUM), List.of(Sheerness.NONE), List.of(Stretch.NONE, Stretch.SLIGHT), null, ALL_SEASONS)),
            Map.entry("TRAINING_PANTS", new Rule(List.of(Map.of(POLYESTER, 100), Map.of(COTTON, 80, POLYESTER, 20),
                    Map.of(POLYESTER, 90, POLYURETHANE, 10)), List.of(THIN, MEDIUM), List.of(Sheerness.NONE),
                    List.of(GOOD), null, ALL_SEASONS)),
            Map.entry("SHORTS", new Rule(List.of(Map.of(COTTON, 100), Map.of(POLYESTER, 100),
                    Map.of(LINEN, 55, COTTON, 45)), List.of(THIN), List.of(Sheerness.NONE, SLIGHT),
                    List.of(Stretch.SLIGHT), null, Set.of(SUMMER))));

    private MaterialRules() {}

    static Rule of(String subType) {
        Rule rule = RULES.get(subType);
        if (rule == null) {
            throw new IllegalArgumentException("소재 규칙이 없는 세부 유형입니다: " + subType);
        }
        return rule;
    }

    static Set<String> subTypes() {
        return RULES.keySet();
    }
}
