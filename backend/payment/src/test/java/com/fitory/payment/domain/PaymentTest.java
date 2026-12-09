package com.fitory.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

class PaymentTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant LATER = NOW.plusSeconds(60);

    private Payment payment(PaymentStatus status) {
        Payment p = BeanUtils.instantiateClass(Payment.class);
        ReflectionTestUtils.setField(p, "orderId", 1L);
        ReflectionTestUtils.setField(p, "amount", status == PaymentStatus.CANCELLED_BEFORE_PAY ? null : 59000);
        ReflectionTestUtils.setField(p, "status", status);
        ReflectionTestUtils.setField(p, "createdAt", NOW);
        ReflectionTestUtils.setField(p, "updatedAt", NOW);
        return p;
    }

    @Test
    void 결제된_것만_환불한다() {
        Payment p = payment(PaymentStatus.PAID);

        assertThat(p.refund(LATER)).isTrue();
        assertThat(p.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(p.getUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void 거절_이미_환불_결제_전_취소는_그대로_둔다() {
        assertUnchanged(PaymentStatus.DECLINED);
        assertUnchanged(PaymentStatus.REFUNDED);
        assertUnchanged(PaymentStatus.CANCELLED_BEFORE_PAY);
    }

    private void assertUnchanged(PaymentStatus status) {
        Payment p = payment(status);
        assertThat(p.refund(LATER)).as("%s refund", status).isFalse();
        assertThat(p.getStatus()).as("%s status", status).isEqualTo(status);
        assertThat(p.getUpdatedAt()).as("%s updatedAt", status).isEqualTo(NOW);
    }
}
