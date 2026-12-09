package com.fitory.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class OrderTest {

    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-01T00:00:05Z");
    private static final ShippingFeePolicy SHIPPING = new ShippingFeePolicy(50000, 3000);
    private static final ShippingAddress ADDRESS =
            new ShippingAddress("홍길동", "01012345678", "04524", "서울시 중구 세종대로 1", "101호");

    private static List<OrderLine> twoLines() {
        return List.of(
                new OrderLine(11, 101, "브랜드A", "셔츠", "M", "/images/products/11.svg", 15000, 2),
                new OrderLine(12, 102, "브랜드B", "바지", "L", "/images/products/12.svg", 9000, 1));
    }

    private static Order placed() {
        return Order.place(UUID.randomUUID(), 1, twoLines(), SHIPPING, ADDRESS, true, T0);
    }

    @Test
    void 주문을_만들면_처리_중이고_금액을_계산하고_줄을_묶는다() {
        UUID requestId = UUID.randomUUID();
        Order order = Order.place(requestId, 1, twoLines(), SHIPPING, ADDRESS, true, T0);

        assertThat(order.getRequestId()).isEqualTo(requestId);
        assertThat(order.getMemberId()).isEqualTo(1L);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(order.getFailureReason()).isNull();
        assertThat(order.getItemsAmount()).isEqualTo(39000);
        assertThat(order.getShippingFee()).isEqualTo(3000);
        assertThat(order.getTotalAmount()).isEqualTo(42000);
        assertThat(order.isFromCart()).isTrue();
        assertThat(order.isWorkflowStarted()).isFalse();
        assertThat(order.getRecipient()).isEqualTo("홍길동");
        assertThat(order.getPhone()).isEqualTo("01012345678");
        assertThat(order.getZipcode()).isEqualTo("04524");
        assertThat(order.getAddress1()).isEqualTo("서울시 중구 세종대로 1");
        assertThat(order.getAddress2()).isEqualTo("101호");
        assertThat(order.getCreatedAt()).isEqualTo(T0);
        assertThat(order.getUpdatedAt()).isEqualTo(T0);
        assertThat(order.getLines()).hasSize(2);
        assertThat(order.getLines()).allSatisfy(line -> assertThat(line.getOrder()).isSameAs(order));
        assertThat(order.getLines()).extracting(OrderLine::amount).containsExactly(30000, 9000);
    }

    @Test
    void 줄이_없으면_주문을_만들_수_없다() {
        assertThatThrownBy(() -> Order.place(UUID.randomUUID(), 1, List.of(), SHIPPING, ADDRESS, false, T0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 확정은_한_번만_바꾸고_두_번째는_아무것도_하지_않는다() {
        Order order = placed();

        assertThat(order.confirm(T1)).isTrue();
        assertThat(order.confirm(T1)).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.getUpdatedAt()).isEqualTo(T1);
    }

    @Test
    void 실패는_한_번만_바꾸고_사유를_남긴다() {
        Order order = placed();

        assertThat(order.fail(FailureReason.TIMEOUT, T1)).isTrue();
        assertThat(order.fail(FailureReason.TIMEOUT, T1)).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(order.getFailureReason()).isEqualTo(FailureReason.TIMEOUT);
        assertThat(order.getUpdatedAt()).isEqualTo(T1);
    }

    @Test
    void 확정된_주문은_실패로_실패한_주문은_확정으로_바꿀_수_없다() {
        Order confirmed = placed();
        confirmed.confirm(T1);
        assertThatThrownBy(() -> confirmed.fail(FailureReason.PAYMENT_DECLINED, T1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(confirmed.getStatus()).isEqualTo(OrderStatus.CONFIRMED);

        Order failed = placed();
        failed.fail(FailureReason.OUT_OF_STOCK, T1);
        assertThatThrownBy(() -> failed.confirm(T1)).isInstanceOf(IllegalStateException.class);
        assertThat(failed.getStatus()).isEqualTo(OrderStatus.FAILED);
    }

    /** 줄 11(수량 3), 줄 12(수량 1)인 확정 주문. */
    private static Order confirmedForCancel() {
        Order order = Order.place(UUID.randomUUID(), 1,
                List.of(new OrderLine(11, 101, "브랜드A", "셔츠", "M", "/images/products/11.svg", 15000, 3),
                        new OrderLine(12, 102, "브랜드B", "바지", "L", "/images/products/12.svg", 9000, 1)),
                SHIPPING, ADDRESS, false, T0);
        ReflectionTestUtils.setField(order.getLines().get(0), "id", 11L);
        ReflectionTestUtils.setField(order.getLines().get(1), "id", 12L);
        order.confirm(T0);
        return order;
    }

    @Test
    void Q1_취소_신청한_수량을_잡아_둔다() {
        OrderLine line = confirmedForCancel().line(11).orElseThrow();

        line.holdForCancel(2);

        assertThat(line.getCancelRequestedQuantity()).isEqualTo(2);
        assertThat(line.cancellableQuantity()).isEqualTo(1);
        assertThat(line.remainingQuantity()).isEqualTo(3);
    }

    @Test
    void Q2_신청_가능_수량을_넘거나_0이면_잡을_수_없다() {
        OrderLine line = confirmedForCancel().line(11).orElseThrow();
        line.holdForCancel(2);

        assertThatThrownBy(() -> line.holdForCancel(2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> line.holdForCancel(0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(line.getCancelRequestedQuantity()).isEqualTo(2);
    }

    @Test
    void Q3_잡아_둔_수량을_푼다() {
        OrderLine line = confirmedForCancel().line(11).orElseThrow();
        line.holdForCancel(2);

        line.releaseCancelHold(2);

        assertThat(line.getCancelRequestedQuantity()).isZero();
        assertThat(line.cancellableQuantity()).isEqualTo(3);
        assertThatThrownBy(() -> line.releaseCancelHold(1)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void Q4_잡아_둔_수량을_취소_완료로_옮긴다() {
        OrderLine line = confirmedForCancel().line(11).orElseThrow();
        line.holdForCancel(2);

        line.completeCancel(2);

        assertThat(line.getCancelRequestedQuantity()).isZero();
        assertThat(line.getCancelledQuantity()).isEqualTo(2);
        assertThat(line.remainingQuantity()).isEqualTo(1);
        assertThat(line.cancellableQuantity()).isEqualTo(1);
        assertThatThrownBy(() -> line.completeCancel(1)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void Q5_한_줄만_전부_취소하면_주문은_확정_그대로이고_일부_취소다() {
        Order order = confirmedForCancel();
        List<CancellationLine> cancel = List.of(new CancellationLine(12, 102, 1));
        order.holdForCancellation(cancel);

        assertThat(order.completeCancellation(cancel, T1)).isFalse();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.isPartiallyCancelled()).isTrue();
        assertThat(order.acceptsCancellation()).isTrue();
        assertThat(order.hasCancellableLine()).isTrue();
        assertThat(order.getUpdatedAt()).isEqualTo(T1);
    }

    @Test
    void Q6_모든_줄을_전부_취소하면_주문이_취소된다() {
        Order order = confirmedForCancel();
        List<CancellationLine> first = List.of(new CancellationLine(12, 102, 1));
        order.holdForCancellation(first);
        order.completeCancellation(first, T1);
        List<CancellationLine> rest = List.of(new CancellationLine(11, 101, 3));
        order.holdForCancellation(rest);

        assertThat(order.completeCancellation(rest, T1)).isTrue();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.isPartiallyCancelled()).isFalse();
        assertThat(order.acceptsCancellation()).isFalse();
        assertThat(order.hasCancellableLine()).isFalse();
    }

    @Test
    void Q7_취소된_주문은_확정하지_않는다() {
        Order order = confirmedForCancel();
        List<CancellationLine> all = List.of(new CancellationLine(11, 101, 3), new CancellationLine(12, 102, 1));
        order.holdForCancellation(all);
        order.completeCancellation(all, T1);

        assertThat(order.confirm(T1)).isFalse();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void Q8_주문에_없는_줄은_취소할_수_없다() {
        Order order = confirmedForCancel();

        assertThatThrownBy(() -> order.holdForCancellation(List.of(new CancellationLine(99, 101, 1))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(order.line(99)).isEmpty();
    }
}
