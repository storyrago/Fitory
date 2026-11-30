package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FitTest {

    @Test
    void 하의는_표시_이름이_다르다() {
        assertThat(Fit.SEMI_OVER.displayName(Category.TOP)).isEqualTo("세미오버");
        assertThat(Fit.SEMI_OVER.displayName(Category.OUTER)).isEqualTo("세미오버");
        assertThat(Fit.SEMI_OVER.displayName(Category.BOTTOM)).isEqualTo("세미와이드");
        assertThat(Fit.REGULAR.displayName(Category.BOTTOM)).isEqualTo("스트레이트");
        assertThat(Fit.OVER.displayName(Category.BOTTOM)).isEqualTo("와이드");
        assertThat(Fit.SLIM.displayName(Category.BOTTOM)).isEqualTo("슬림");
    }
}
