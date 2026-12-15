package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.RatingBaseline.ReviewStat;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class RatingBaselineTest {

    @Test
    void 후기가_없으면_C는_4이고_m은_1이다() {
        assertThat(RatingBaseline.from(List.of())).isEqualTo(new RatingBaseline(new BigDecimal("4.00"), 1));
        assertThat(RatingBaseline.from(List.of(new ReviewStat(0, 0)))).isEqualTo(RatingBaseline.DEFAULT);
    }

    @Test
    void C는_별점_합을_후기_수로_나눈_값이고_m은_후기_수_중앙값이다() {
        RatingBaseline b = RatingBaseline.from(List.of(new ReviewStat(1, 5), new ReviewStat(10, 45), new ReviewStat(10, 30)));

        assertThat(b.averageRating()).isEqualByComparingTo("3.81");
        assertThat(b.priorCount()).isEqualTo(10);
    }

    @Test
    void 짝수_개면_가운데_둘의_평균을_반올림한다() {
        RatingBaseline b = RatingBaseline.from(List.of(new ReviewStat(2, 8), new ReviewStat(5, 20)));

        assertThat(b.averageRating()).isEqualByComparingTo("4.00");
        assertThat(b.priorCount()).isEqualTo(4);
    }
}
