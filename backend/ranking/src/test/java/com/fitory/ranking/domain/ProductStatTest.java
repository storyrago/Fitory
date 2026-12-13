package com.fitory.ranking.domain;

import static com.fitory.ranking.support.Stats.OLD;
import static com.fitory.ranking.support.Stats.stat;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProductStatTest {

    @Test
    void 평균_별점은_소수_첫째_자리로_반올림하고_후기가_없으면_null이다() {
        // 17 / 4 = 4.25 → 4.3
        assertThat(stat(1, "HOODIE", 0, 4, 17, OLD).averageRating()).isEqualTo(4.3);
        assertThat(stat(2, "HOODIE", 0).averageRating()).isNull();
    }
}
