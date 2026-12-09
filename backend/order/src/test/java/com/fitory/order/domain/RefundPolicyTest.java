package com.fitory.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class RefundPolicyTest {

    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");
    private static final ShippingFeePolicy SHIPPING = new ShippingFeePolicy(50000, 3000);
    private static final ShippingAddress ADDRESS =
            new ShippingAddress("홍길동", "01012345678", "04524", "서울시 중구 세종대로 1", "101호");

    private final RefundPolicy policy = new RefundPolicy(SHIPPING);

    /** 단가와 수량 쌍으로 주문을 만든다. 줄 번호는 1부터. */
    private static Order order(int... priceAndQuantity) {
        List<OrderLine> lines = new ArrayList<>();
        for (int i = 0; i < priceAndQuantity.length; i += 2) {
            long variant = 101 + i / 2;
            lines.add(new OrderLine(variant * 10, variant, "브랜드", "상품", "M", null,
                    priceAndQuantity[i], priceAndQuantity[i + 1]));
        }
        Order order = Order.place(UUID.randomUUID(), 1, lines, SHIPPING, ADDRESS, false, T0);
        for (int i = 0; i < order.getLines().size(); i++) {
            ReflectionTestUtils.setField(order.getLines().get(i), "id", (long) i + 1);
        }
        return order;
    }

    private static void cancelled(Order order, long lineId, int quantity) {
        ReflectionTestUtils.setField(order.line(lineId).orElseThrow(), "cancelledQuantity", quantity);
    }

    @Test
    void R1_무료배송이_유지되면_상품_금액만큼_돌려준다() {
        Order order = order(30000, 3);

        assertThat(policy.quote(order, Map.of(1L, 1), 0)).isEqualTo(new RefundQuote(30000, 30000, false));
    }

    @Test
    void R2_무료배송_기준_아래로_내려가면_배송비를_뺀다() {
        Order order = order(30000, 2);

        assertThat(policy.quote(order, Map.of(1L, 1), 0)).isEqualTo(new RefundQuote(30000, 27000, true));
    }

    @Test
    void R3_처음부터_배송비를_냈으면_상품_금액만큼_돌려준다() {
        Order order = order(20000, 2);

        assertThat(policy.quote(order, Map.of(1L, 1), 0)).isEqualTo(new RefundQuote(20000, 20000, false));
    }

    @Test
    void R4_배송비가_취소_금액보다_크면_환불액은_0이다() {
        Order order = order(49000, 1, 2000, 1);

        assertThat(policy.quote(order, Map.of(2L, 1), 0)).isEqualTo(new RefundQuote(2000, 0, true));
    }

    @Test
    void R5_나눠서_취소해도_환불_합은_결제액과_같다() {
        Order order = order(30000, 2);
        cancelled(order, 1, 1);

        RefundQuote quote = policy.quote(order, Map.of(1L, 1), 27000);

        assertThat(quote).isEqualTo(new RefundQuote(30000, 33000, false));
        assertThat(27000 + quote.refundAmount()).isEqualTo(60000);
    }

    @Test
    void R5b_덜_돌려준_돈은_마지막_취소에서_돌려준다() {
        Order order = order(49000, 1, 2000, 1);
        cancelled(order, 2, 1);

        RefundQuote quote = policy.quote(order, Map.of(1L, 1), 0);

        assertThat(quote.cancelItemsAmount()).isEqualTo(49000);
        assertThat(quote.refundAmount()).isEqualTo(51000);
        assertThat(0 + quote.refundAmount()).isEqualTo(51000);
    }

    @Test
    void R6_전부_취소하면_배송비까지_돌려준다() {
        Order order = order(20000, 2);

        assertThat(policy.quote(order, Map.of(1L, 2), 0)).isEqualTo(new RefundQuote(40000, 43000, false));
    }
}
