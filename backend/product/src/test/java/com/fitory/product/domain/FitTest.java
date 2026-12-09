package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FitTest {

    @Test
    void 하의는_표시_이름이_다르다() {
        assertThat(Fit.SEMI_OVER.displayName(Category.TOP)).isEqualTo("세미오버");
        assertThat(Fit.SEMI_OVER.displayName(Category.OUTER)).isEqualTo("세미오버");
        assertThat(Fit.SEMI_OVER.displayName(Category.BOTTOM)).isEqualTo("세미와이드");
        assertThat(Fit.REGULAR.displayName(Category.BOTTOM)).isEqualTo("레귤러");
        assertThat(Fit.OVER.displayName(Category.BOTTOM)).isEqualTo("와이드");
        assertThat(Fit.SLIM.displayName(Category.BOTTOM)).isEqualTo("슬림");
    }

    @Test
    void 바지는_핏과_실루엣을_함께_보여_준다() {
        assertThat(Fit.SEMI_OVER.displayName(Category.BOTTOM, Silhouette.TAPERED)).isEqualTo("세미와이드 · 테이퍼드");
        assertThat(Fit.REGULAR.displayName(Category.BOTTOM, Silhouette.STRAIGHT)).isEqualTo("레귤러 · 스트레이트");
        assertThat(Fit.OVER.displayName(Category.BOTTOM, Silhouette.BALLOON)).isEqualTo("와이드 · 벌룬");
    }

    @Test
    void 실루엣이_없으면_핏_이름만_보여_준다() {
        assertThat(Fit.OVER.displayName(Category.TOP, null)).isEqualTo("오버");
    }
}
