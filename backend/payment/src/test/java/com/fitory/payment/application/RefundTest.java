package com.fitory.payment.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.payment.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class RefundTest extends IntegrationTest {

    @Autowired
    PaymentService service;

    /** 주문 1을 60,000원 결제해 둔다. */
    @BeforeEach
    void setUp() {
        assertThat(service.pay(1, 60000).approved()).isTrue();
    }

    private long refunds() {
        return jdbc.sql("SELECT count(*) FROM refunds").query(Long.class).single();
    }

    private long refundedSum(long orderId) {
        return jdbc.sql("SELECT coalesce(sum(amount), 0) FROM refunds WHERE order_id = ?")
                .param(orderId).query(Long.class).single();
    }

    @Test
    void 취소_건만큼_환불을_기록하고_결제_상태는_그대로_둔다() {
        assertThat(service.refund(100, 1, 27000)).isTrue();

        Map<String, Object> row = jdbc.sql("SELECT cancellation_id, order_id, amount FROM refunds").query().singleRow();
        assertThat(((Number) row.get("cancellation_id")).longValue()).isEqualTo(100);
        assertThat(((Number) row.get("order_id")).longValue()).isEqualTo(1);
        assertThat(((Number) row.get("amount")).intValue()).isEqualTo(27000);
        assertThat(status(1)).isEqualTo("PAID");
    }

    @Test
    void 같은_취소_번호가_두_번_와도_한_번만_환불한다() {
        assertThat(service.refund(100, 1, 27000)).isTrue();
        assertThat(service.refund(100, 1, 27000)).isFalse();

        assertThat(refunds()).isEqualTo(1);
    }

    @Test
    void 여러_취소_건으로_결제액까지_환불할_수_있다() {
        assertThat(service.refund(100, 1, 27000)).isTrue();
        assertThat(service.refund(101, 1, 33000)).isTrue();

        assertThat(refundedSum(1)).isEqualTo(60000);
    }

    @Test
    void 결제액보다_많이_환불할_수_없다() {
        service.refund(100, 1, 27000);

        assertThatThrownBy(() -> service.refund(101, 1, 33001)).isInstanceOf(RefundRejectedException.class);

        assertThat(refunds()).isEqualTo(1);
    }

    @Test
    void 결제된_상태가_아니거나_기록이_없는_주문은_환불할_수_없다() {
        gateway.willReturn(ChargeResult.declined("CARD_DECLINED"));
        service.pay(2, 60000);
        gateway.reset();
        service.cancel(3);
        service.pay(5, 60000);
        service.cancel(5);
        assertThat(status(2)).isEqualTo("DECLINED");
        assertThat(status(3)).isEqualTo("CANCELLED_BEFORE_PAY");
        assertThat(status(5)).isEqualTo("REFUNDED");

        assertThatThrownBy(() -> service.refund(100, 2, 1000)).isInstanceOf(RefundRejectedException.class);
        assertThatThrownBy(() -> service.refund(101, 3, 1000)).isInstanceOf(RefundRejectedException.class);
        assertThatThrownBy(() -> service.refund(102, 4, 1000)).isInstanceOf(RefundRejectedException.class);
        assertThatThrownBy(() -> service.refund(103, 5, 1000)).isInstanceOf(RefundRejectedException.class);

        assertThat(refunds()).isZero();
    }

    @Test
    void 환불액이_0이면_거부한다() {
        assertThatThrownBy(() -> service.refund(100, 1, 0)).isInstanceOf(RefundRejectedException.class);
        assertThat(refunds()).isZero();
    }
}
