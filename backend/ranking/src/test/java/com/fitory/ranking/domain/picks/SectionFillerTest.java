package com.fitory.ranking.domain.picks;

import static com.fitory.ranking.support.Stats.OLD;
import static com.fitory.ranking.support.Stats.stat;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.RatingBaseline;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SectionFillerTest {

    private static final LocalDate TODAY = LocalDate.parse("2026-12-14");
    private static final RatingBaseline BASE = new RatingBaseline(new BigDecimal("4.00"), 1);
    private static final PickRules RULES = new PickRules(20, 3, 4, 3, 0.5, 30, 2, 2);

    private static List<Long> ids(List<Pick> picks) {
        return picks.stream().map(p -> p.stat().productId()).toList();
    }

    @Test
    void 흔한_상품과_이미_산_상품을_빼고_보정_평점_순으로_채운다() {
        // 합 160, 절반 80. 1번(100)이 흔한 상품이다
        List<ProductStat> hoodies = List.of(
                stat(1, "HOODIE", 100, 30, 150, OLD),
                stat(2, "HOODIE", 30, 10, 48, OLD),   // (48 + 4) / 11 = 4.73
                stat(3, "HOODIE", 20, 1, 5, OLD),     // (5 + 4) / 2 = 4.5
                stat(5, "HOODIE", 10),                // 4.0
                stat(6, "HOODIE", 0, 2, 4, OLD));     // (4 + 4) / 3 = 2.67

        List<Pick> picks = SectionFiller.fill(hoodies, Set.of(3L), BASE, 20, TODAY, RULES);

        assertThat(ids(picks)).containsExactly(2L, 5L, 6L);
        assertThat(picks).noneMatch(Pick::isNew);
    }

    @Test
    void 출시_30일_이내이고_후기가_없는_상품은_최신순으로_최대_두_자리를_앞에_받는다() {
        List<ProductStat> hoodies = List.of(
                stat(1, "HOODIE", 0, 0, 0, TODAY.minusDays(29)),   // 신상품(경계)
                stat(2, "HOODIE", 0, 0, 0, TODAY.minusDays(30)),   // 31일째라 신상품이 아니다
                stat(3, "HOODIE", 0, 0, 0, TODAY),                 // 신상품
                stat(4, "HOODIE", 0, 0, 0, TODAY.minusDays(1)),    // 신상품이지만 세 번째
                stat(5, "HOODIE", 0, 1, 5, TODAY),                 // 후기가 있어 신상품이 아니다
                stat(6, "HOODIE", 0, 5, 25, OLD));

        List<Pick> picks = SectionFiller.fill(hoodies, Set.of(), BASE, 4, TODAY, RULES);

        assertThat(ids(picks)).containsExactly(3L, 4L, 6L, 5L);
        assertThat(picks).extracting(Pick::isNew).containsExactly(true, true, false, false);
    }

    @Test
    void 신상품이_없으면_그_자리도_보정_평점_순으로_채운다() {
        List<ProductStat> hoodies = List.of(stat(1, "HOODIE", 0, 2, 10, OLD), stat(2, "HOODIE", 0, 1, 3, OLD));

        assertThat(ids(SectionFiller.fill(hoodies, Set.of(), BASE, 2, TODAY, RULES))).containsExactly(1L, 2L);
    }

    @Test
    void 보정_평점이_같으면_판매량이_적은_쪽_그다음_번호가_작은_쪽이_먼저다() {
        // 판매량 합 0이라 흔한 상품이 없다. 모두 후기가 없어 보정 평점 4.0
        List<ProductStat> same = List.of(stat(3, "HOODIE", 0), stat(1, "HOODIE", 0), stat(2, "HOODIE", 0));

        assertThat(ids(SectionFiller.fill(same, Set.of(), BASE, 3, TODAY, RULES))).containsExactly(1L, 2L, 3L);

        // 판매량이 있으면 적은 쪽이 먼저. 합 13, 절반 6.5 → 10인 4번은 흔한 상품
        List<ProductStat> sold = List.of(stat(4, "HOODIE", 10), stat(5, "HOODIE", 2), stat(6, "HOODIE", 1));
        assertThat(ids(SectionFiller.fill(sold, Set.of(), BASE, 3, TODAY, RULES))).containsExactly(6L, 5L);
    }

    @Test
    void 후보가_모자라면_모자란_채로_둔다() {
        assertThat(SectionFiller.fill(List.of(stat(1, "HOODIE", 0)), Set.of(), BASE, 7, TODAY, RULES)).hasSize(1);
        assertThat(SectionFiller.fill(List.of(), Set.of(), BASE, 7, TODAY, RULES)).isEmpty();
    }
}
