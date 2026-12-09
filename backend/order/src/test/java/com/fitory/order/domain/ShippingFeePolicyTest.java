package com.fitory.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ShippingFeePolicyTest {

    private final ShippingFeePolicy policy = new ShippingFeePolicy(50000, 3000);

    @Test
    void 기준_금액_미만이면_배송비를_받고_이상이면_무료다() {
        assertThat(policy.feeFor(49999)).isEqualTo(3000);
        assertThat(policy.feeFor(50000)).isZero();
        assertThat(policy.feeFor(0)).isEqualTo(3000);
    }

    @Test
    void 설정값이_음수면_거부한다() {
        assertThatThrownBy(() -> new ShippingFeePolicy(-1, 3000)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ShippingFeePolicy(50000, -1)).isInstanceOf(IllegalArgumentException.class);
    }
}
