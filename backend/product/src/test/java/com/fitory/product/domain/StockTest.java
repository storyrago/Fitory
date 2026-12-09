package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class StockTest {

    private Stock stock(int quantity) {
        Stock stock = new Stock();
        ReflectionTestUtils.setField(stock, "variantId", 1L);
        ReflectionTestUtils.setField(stock, "quantity", quantity);
        return stock;
    }

    @Test
    void 재고만큼_차감하면_0이_된다() {
        Stock stock = stock(5);
        stock.deduct(5);
        assertThat(stock.getQuantity()).isZero();
    }

    @Test
    void 재고보다_많거나_0_이하로_차감하면_거부하고_재고는_그대로다() {
        Stock stock = stock(5);
        assertThat(stock.canDeduct(6)).isFalse();
        assertThat(stock.canDeduct(0)).isFalse();
        assertThat(stock.canDeduct(5)).isTrue();
        assertThatThrownBy(() -> stock.deduct(6)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> stock.deduct(0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(stock.getQuantity()).isEqualTo(5);
    }

    @Test
    void 복구하면_재고가_늘고_0_이하는_거부한다() {
        Stock stock = stock(5);
        stock.restore(2);
        assertThat(stock.getQuantity()).isEqualTo(7);
        assertThatThrownBy(() -> stock.restore(0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(stock.getQuantity()).isEqualTo(7);
    }
}
