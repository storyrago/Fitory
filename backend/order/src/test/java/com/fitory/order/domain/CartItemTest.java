package com.fitory.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class CartItemTest {

    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-01T00:05:00Z");

    @Test
    void 수량이_1에서_10이_아니면_만들_수_없다() {
        assertThatThrownBy(() -> new CartItem(1, 101, 0, T0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CartItem(1, 101, 11, T0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 더한_수량이_10까지면_더하고_넘으면_거부하고_그대로_둔다() {
        CartItem item = new CartItem(1, 101, 4, T0);
        item.add(6, T1);
        assertThat(item.getQuantity()).isEqualTo(10);

        CartItem other = new CartItem(1, 102, 4, T0);
        assertThatThrownBy(() -> other.add(7, T1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(other.getQuantity()).isEqualTo(4);
    }

    @Test
    void 수량을_바꾸면_수정_시각도_바뀐다() {
        CartItem item = new CartItem(1, 101, 4, T0);
        item.changeQuantity(3, T1);

        assertThat(item.getQuantity()).isEqualTo(3);
        assertThat(item.getCreatedAt()).isEqualTo(T0);
        assertThat(item.getUpdatedAt()).isEqualTo(T1);
    }
}
