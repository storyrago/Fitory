package com.fitory.ranking.domain.picks;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.ranking.domain.picks.InterestRanking.Interest;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class InterestRankingTest {

    private static final LocalDate D1 = LocalDate.parse("2026-12-01");
    private static final LocalDate D2 = LocalDate.parse("2026-12-02");

    @Test
    void 점수는_조회_수와_구매_수_곱하기_가중치의_합이고_높은_순으로_최대_세_개다() {
        List<Interest> top = InterestRanking.top(List.of(
                new SubTypeActivity("HOODIE", 2, 0, D1),
                new SubTypeActivity("COAT", 1, 1, D1),
                new SubTypeActivity("DENIM", 3, 0, D1),
                new SubTypeActivity("SHIRT", 1, 0, D1)), 3, 2, 3);

        assertThat(top).containsExactly(new Interest("COAT", 4), new Interest("DENIM", 3), new Interest("HOODIE", 2));
    }

    @Test
    void 점수가_같으면_최근_조회가_늦은_쪽이_먼저이고_조회가_없으면_뒤다() {
        List<Interest> top = InterestRanking.top(List.of(
                new SubTypeActivity("HOODIE", 3, 0, D1),
                new SubTypeActivity("COAT", 0, 1, null),
                new SubTypeActivity("DENIM", 3, 0, D2)), 3, 2, 3);

        assertThat(top).extracting(Interest::subType).containsExactly("DENIM", "HOODIE", "COAT");
    }

    @Test
    void 점수와_최근_조회가_같으면_코드_표_순서다() {
        List<Interest> top = InterestRanking.top(List.of(
                new SubTypeActivity("KNIT", 1, 0, D1),
                new SubTypeActivity("SHIRT", 1, 0, D1)), 3, 2, 3);

        assertThat(top).extracting(Interest::subType).containsExactly("SHIRT", "KNIT");
    }

    @Test
    void 점수가_0인_세부_유형은_고르지_않는다() {
        assertThat(InterestRanking.top(List.of(new SubTypeActivity("HOODIE", 0, 0, null)), 3, 2, 3)).isEmpty();
    }

    @Test
    void 찜은_한_개에_찜_가중치만큼_센다() {
        List<Interest> top = InterestRanking.top(List.of(
                new SubTypeActivity("COAT", 0, 0, 1, null),
                new SubTypeActivity("HOODIE", 1, 0, 0, D1),
                new SubTypeActivity("DENIM", 1, 1, 1, D1)), 3, 2, 3);

        assertThat(top).containsExactly(new Interest("DENIM", 6), new Interest("COAT", 2), new Interest("HOODIE", 1));
    }
}
