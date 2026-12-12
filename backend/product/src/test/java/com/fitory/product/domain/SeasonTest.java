package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Month;
import org.junit.jupiter.api.Test;

class SeasonTest {

    @Test
    void 달로_계절을_정한다() {
        assertThat(Season.of(Month.MARCH)).isEqualTo(Season.SPRING);
        assertThat(Season.of(Month.MAY)).isEqualTo(Season.SPRING);
        assertThat(Season.of(Month.JUNE)).isEqualTo(Season.SUMMER);
        assertThat(Season.of(Month.NOVEMBER)).isEqualTo(Season.FALL);
        assertThat(Season.of(Month.DECEMBER)).isEqualTo(Season.WINTER);
        assertThat(Season.of(Month.FEBRUARY)).isEqualTo(Season.WINTER);
    }

    @Test
    void 마지막_달과_다음_계절() {
        assertThat(Season.WINTER.lastMonth()).isEqualTo(Month.FEBRUARY);
        assertThat(Season.FALL.lastMonth()).isEqualTo(Month.NOVEMBER);
        assertThat(Season.WINTER.next()).isEqualTo(Season.SPRING);
        assertThat(Season.SPRING.next()).isEqualTo(Season.SUMMER);
    }
}
