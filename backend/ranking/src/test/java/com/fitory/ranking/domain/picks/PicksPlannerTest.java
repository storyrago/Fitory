package com.fitory.ranking.domain.picks;

import static com.fitory.ranking.support.Stats.stat;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.RatingBaseline;
import com.fitory.ranking.domain.picks.PicksPlanner.PicksPlan;
import com.fitory.ranking.domain.picks.PicksPlanner.PlannedSection;
import com.fitory.ranking.domain.picks.PicksPlanner.Reason;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PicksPlannerTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-14");
    private static final PickRules RULES = new PickRules(20, 3, 4, 3, 0.5, 30, 2, 2);

    /** 세부 유형마다 판매량 0인 상품 count개. 번호는 start부터. */
    private static List<ProductStat> many(String subType, long start, int count) {
        List<ProductStat> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(stat(start + i, subType, 0));
        }
        return list;
    }

    private static List<ProductStat> catalog() {
        List<ProductStat> all = new ArrayList<>();
        all.addAll(many("HOODIE", 100, 30));
        all.addAll(many("SHIRT", 200, 30));
        all.addAll(many("COAT", 300, 30));
        all.addAll(many("DENIM", 400, 30));
        all.add(stat(500, "SHIRT", 50));     // 상의에서 셔츠가 가장 많이 팔렸다
        all.add(stat(501, "COAT", 40));
        all.add(stat(502, "DENIM", 30));
        return all;
    }

    @Test
    void 관심_세부_유형이_있으면_점수_비율로_자리를_나눈_개인화_구역이다() {
        PicksPlan plan = PicksPlanner.plan(catalog(), RatingBaseline.DEFAULT, List.of(
                new SubTypeActivity("HOODIE", 3, 0, TODAY),
                new SubTypeActivity("COAT", 1, 0, TODAY)), Set.of(), TODAY, RULES);

        assertThat(plan.personalized()).isTrue();
        assertThat(plan.sections()).extracting(PlannedSection::subType).containsExactly("HOODIE", "COAT");
        assertThat(plan.sections()).extracting(PlannedSection::reason).containsOnly(Reason.VIEWED);
        assertThat(plan.sections()).extracting(s -> s.picks().size()).containsExactly(15, 5);
    }

    @Test
    void 이미_산_상품은_개인화_구역에서_빠진다() {
        PicksPlan plan = PicksPlanner.plan(catalog(), RatingBaseline.DEFAULT,
                List.of(new SubTypeActivity("HOODIE", 1, 0, TODAY)), Set.of(100L), TODAY, RULES);

        assertThat(plan.sections().getFirst().picks()).noneMatch(p -> p.stat().productId() == 100L);
    }

    @Test
    void 기록이_없으면_카테고리마다_판매량_합이_가장_큰_세부_유형으로_7_7_6자리다() {
        PicksPlan plan = PicksPlanner.plan(catalog(), RatingBaseline.DEFAULT, List.of(), Set.of(100L, 200L), TODAY,
                RULES);

        assertThat(plan.personalized()).isFalse();
        assertThat(plan.sections()).extracting(PlannedSection::subType).containsExactly("SHIRT", "COAT", "DENIM");
        assertThat(plan.sections()).extracting(PlannedSection::reason).containsOnly(Reason.POPULAR_CATEGORY);
        assertThat(plan.sections()).extracting(s -> s.picks().size()).containsExactly(7, 7, 6);
        // 대체 구역은 이미 산 상품을 빼지 않는다. 판매량 1위(500)는 흔한 상품이라 빠진다
        List<Long> shirtIds = plan.sections().getFirst().picks().stream().map(p -> p.stat().productId()).toList();
        assertThat(shirtIds).contains(200L).doesNotContain(500L);
    }

    @Test
    void 판매량이_같은_세부_유형은_코드_표_순서가_앞선_쪽이다() {
        PicksPlan plan = PicksPlanner.plan(List.of(stat(1, "KNIT", 0), stat(2, "SHIRT", 0)), RatingBaseline.DEFAULT,
                List.of(), Set.of(), TODAY, RULES);

        assertThat(plan.sections()).extracting(PlannedSection::subType).containsExactly("SHIRT");
        assertThat(plan.sections().getFirst().picks()).hasSize(1);
    }

    @Test
    void 후보가_하나도_없는_구역은_뺀다() {
        // 후드는 한 개뿐이고 이미 샀다
        PicksPlan plan = PicksPlanner.plan(List.of(stat(1, "HOODIE", 0), stat(2, "COAT", 0)), RatingBaseline.DEFAULT,
                List.of(new SubTypeActivity("HOODIE", 2, 0, TODAY), new SubTypeActivity("COAT", 1, 0, TODAY)),
                Set.of(1L), TODAY, RULES);

        assertThat(plan.sections()).extracting(PlannedSection::subType).containsExactly("COAT");
    }
}
