package com.fitory.payment.infra.temporal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.fitory.payment.application.ChargeResult;
import com.fitory.payment.support.IntegrationTest;
import io.temporal.common.metadata.POJOActivityInterfaceMetadata;
import io.temporal.common.metadata.POJOActivityMethodMetadata;
import io.temporal.failure.ActivityFailure;
import io.temporal.failure.ApplicationFailure;
import io.temporal.testing.TestActivityEnvironment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class PaymentActivitiesTest extends IntegrationTest {

    @Autowired
    PaymentActivitiesImpl impl;

    private TestActivityEnvironment env;
    private PaymentActivities activities;

    @BeforeEach
    void setUp() {
        env = TestActivityEnvironment.newInstance();
        env.registerActivitiesImplementations(impl);
        activities = env.newActivityStub(PaymentActivities.class);
    }

    @AfterEach
    void tearDown() {
        env.close();
    }

    @Test
    void 결제가_승인되면_승인_결과를_돌려준다() {
        PaymentResult result = activities.requestPayment(new RequestPaymentCommand(1, 59000));

        assertThat(result.approved()).isTrue();
        assertThat(result.declineReason()).isNull();
    }

    @Test
    void 결제_거절은_예외가_아니라_결과로_알려_준다() {
        gateway.willReturn(ChargeResult.declined("CARD_DECLINED"));

        PaymentResult result = activities.requestPayment(new RequestPaymentCommand(1, 59000));

        assertThat(result.approved()).isFalse();
        assertThat(result.declineReason()).isEqualTo("CARD_DECLINED");
    }

    @Test
    void 승인된_결제를_취소하면_환불한다() {
        activities.requestPayment(new RequestPaymentCommand(1, 59000));

        activities.cancelPayment(1);

        assertThat(status(1)).isEqualTo("REFUNDED");
    }

    private long refunds() {
        return jdbc.sql("SELECT count(*) FROM refunds").query(Long.class).single();
    }

    @Test
    void 취소_건만큼_환불을_기록한다() {
        activities.requestPayment(new RequestPaymentCommand(1, 60000));

        activities.refundPayment(new RefundPaymentCommand(100, 1, 27000));

        assertThat(refunds()).isEqualTo(1);
        assertThat(status(1)).isEqualTo("PAID");
    }

    @Test
    void 결제액보다_많이_환불하려_하면_재시도하지_않는_실패로_끝난다() {
        activities.requestPayment(new RequestPaymentCommand(1, 60000));
        activities.refundPayment(new RefundPaymentCommand(100, 1, 27000));

        ActivityFailure failure = catchThrowableOfType(ActivityFailure.class, () ->
                activities.refundPayment(new RefundPaymentCommand(101, 1, 33001)));

        assertThat(failure.getCause()).isInstanceOf(ApplicationFailure.class);
        ApplicationFailure cause = (ApplicationFailure) failure.getCause();
        assertThat(cause.isNonRetryable()).isTrue();
        assertThat(cause.getType()).isEqualTo("RefundRejected");
        assertThat(refunds()).isEqualTo(1);
    }

    @Test
    void 액티비티_이름은_order와_맞춘_약속이다() {
        assertThat(POJOActivityInterfaceMetadata.newInstance(PaymentActivities.class).getMethodsMetadata())
                .extracting(POJOActivityMethodMetadata::getActivityTypeName)
                .containsExactlyInAnyOrder("RequestPayment", "CancelPayment", "RefundPayment");
    }
}
