package com.fitory.ranking.domain;

import static com.fitory.ranking.support.Stats.OLD;
import static com.fitory.ranking.support.Stats.stat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class RatingBaselineTest {

    @Test
    void 후기가_하나도_없으면_4점과_1이다() {
        assertThat(RatingBaseline.from(List.of(stat(1, "HOODIE", 10))))
                .isEqualTo(new RatingBaseline(new BigDecimal("4.00"), 1));
    }

    @Test
    void 평균은_전체_별점_합을_후기_수로_나눈_값이고_m은_후기_수_중앙값이다() {
        // 후기 수 1, 3, 10 → 중앙값 3. 별점 합 5 + 12 + 45 = 62, 후기 14개 → 4.428… → 4.43
        RatingBaseline b = RatingBaseline.from(List.of(
                stat(1, "HOODIE", 0, 1, 5, OLD), stat(2, "HOODIE", 0, 3, 12, OLD),
                stat(3, "HOODIE", 0, 10, 45, OLD), stat(4, "HOODIE", 0)));

        assertThat(b.meanRating()).isEqualByComparingTo("4.43");
        assertThat(b.priorCount()).isEqualTo(3);
    }

    @Test
    void 후기가_있는_상품이_짝수면_가운데_두_값의_평균을_반올림한다() {
        // 2와 5 → 3.5 → 4
        RatingBaseline b = RatingBaseline.from(List.of(
                stat(1, "HOODIE", 0, 2, 10, OLD), stat(2, "HOODIE", 0, 5, 20, OLD)));

        assertThat(b.priorCount()).isEqualTo(4);
    }

    @Test
    void 후기가_적은_상품은_평균_쪽으로_당겨진다() {
        RatingBaseline b = new RatingBaseline(new BigDecimal("4.00"), 4);
        ProductStat oneFive = stat(1, "HOODIE", 0, 1, 5, OLD);
        ProductStat manyGood = stat(2, "HOODIE", 0, 50, 230, OLD);

        // (5 + 16) / 5 = 4.2, (230 + 16) / 54 = 4.555…
        assertThat(b.adjusted(oneFive)).isCloseTo(4.2, within(1e-9));
        assertThat(b.adjusted(manyGood)).isCloseTo(246.0 / 54, within(1e-9));
        assertThat(b.adjusted(manyGood)).isGreaterThan(b.adjusted(oneFive));
        assertThat(b.adjusted(stat(3, "HOODIE", 0))).isCloseTo(4.0, within(1e-9));
    }
}
