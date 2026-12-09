package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StockViewTest {

    @Test
    void 재고가_0이면_품절이다() {
        assertThat(StockView.of(0)).isEqualTo(new StockView(StockStatus.SOLD_OUT, null));
    }

    @Test
    void 재고가_1에서_5이면_남은_수량을_알려_준다() {
        assertThat(StockView.of(1)).isEqualTo(new StockView(StockStatus.LOW, 1));
        assertThat(StockView.of(5)).isEqualTo(new StockView(StockStatus.LOW, 5));
    }

    @Test
    void 재고가_6_이상이면_정확한_수량을_내보내지_않는다() {
        assertThat(StockView.of(6)).isEqualTo(new StockView(StockStatus.AVAILABLE, null));
        assertThat(StockView.of(100)).isEqualTo(new StockView(StockStatus.AVAILABLE, null));
    }
}
