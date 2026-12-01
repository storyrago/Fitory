package com.fitory.payment.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.payment.support.IntegrationTest;
import java.time.OffsetDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PaymentServiceTest extends IntegrationTest {

    @Autowired
    PaymentService service;

    @Test
    void 승인되면_PAID로_기록한다() {
        PaymentOutcome outcome = service.pay(1, 59000);

        assertThat(outcome.approved()).isTrue();
        assertThat(outcome.declineReason()).isNull();
        assertThat(status(1)).isEqualTo("PAID");
        assertThat(row(1).get("amount")).isEqualTo(59000);
    }

    @Test
    void 거절되면_사유와_함께_DECLINED로_기록한다() {
        gateway.willReturn(ChargeResult.declined("CARD_DECLINED"));

        PaymentOutcome outcome = service.pay(1, 59000);

        assertThat(outcome.approved()).isFalse();
        assertThat(outcome.declineReason()).isEqualTo("CARD_DECLINED");
        assertThat(status(1)).isEqualTo("DECLINED");
        assertThat(row(1).get("failure_reason")).isEqualTo("CARD_DECLINED");
    }

    @Test
    void 같은_주문을_두_번_결제해도_결제사는_한_번만_부른다() {
        PaymentOutcome first = service.pay(1, 59000);
        PaymentOutcome second = service.pay(1, 59000);

        assertThat(gateway.calls()).isEqualTo(1);
        assertThat(second).isEqualTo(first);
        assertThat(rows(1)).isEqualTo(1);
    }

    @Test
    void 취소가_먼저_오면_기록해_두고_결제하지_않는다() {
        service.cancel(1);

        assertThat(status(1)).isEqualTo("CANCELLED_BEFORE_PAY");
        assertThat(row(1).get("amount")).isNull();

        PaymentOutcome outcome = service.pay(1, 59000);

        assertThat(outcome.approved()).isFalse();
        assertThat(outcome.declineReason()).isEqualTo("CANCELLED");
        assertThat(gateway.calls()).isZero();
        assertThat(status(1)).isEqualTo("CANCELLED_BEFORE_PAY");
    }

    @Test
    void 결제를_기다리는_사이_취소가_먼저_기록되면_결제하지_않는다() throws Exception {
        gateway.hold();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<PaymentOutcome> paying = executor.submit(() -> service.pay(1, 59000));
            assertThat(gateway.awaitCalled(5, TimeUnit.SECONDS)).isTrue();

            service.cancel(1);
            gateway.release();
            PaymentOutcome outcome = paying.get(5, TimeUnit.SECONDS);

            assertThat(outcome.approved()).isFalse();
            assertThat(outcome.declineReason()).isEqualTo("CANCELLED");
            assertThat(rows(1)).isEqualTo(1);
            assertThat(status(1)).isEqualTo("CANCELLED_BEFORE_PAY");
        } finally {
            gateway.release();
            executor.shutdownNow();
        }
    }

    @Test
    void 결제된_주문을_취소하면_환불하고_두_번째_취소는_아무것도_하지_않는다() {
        service.pay(1, 59000);

        service.cancel(1);
        assertThat(status(1)).isEqualTo("REFUNDED");
        OffsetDateTime refundedAt = updatedAt(1);

        service.cancel(1);
        assertThat(status(1)).isEqualTo("REFUNDED");
        assertThat(updatedAt(1)).isEqualTo(refundedAt);
    }

    @Test
    void 거절된_주문을_취소해도_그대로_둔다() {
        gateway.willReturn(ChargeResult.declined("CARD_DECLINED"));
        service.pay(1, 59000);

        service.cancel(1);

        assertThat(status(1)).isEqualTo("DECLINED");
    }
}
