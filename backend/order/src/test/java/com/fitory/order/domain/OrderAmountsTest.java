package com.fitory.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class OrderAmountsTest {

    @Test
    void 품목_금액을_더하고_배송비를_붙여_결제_금액을_만든다() {
        OrderAmounts amounts = OrderAmounts.of(List.of(20000, 9000), new ShippingFeePolicy(50000, 3000));

        assertThat(amounts.itemsAmount()).isEqualTo(29000);
        assertThat(amounts.shippingFee()).isEqualTo(3000);
        assertThat(amounts.totalAmount()).isEqualTo(32000);
    }

    @Test
    void 품목_금액은_단가_곱하기_수량이다() {
        assertThat(OrderLine.lineAmount(15000, 3)).isEqualTo(45000);
    }
}
