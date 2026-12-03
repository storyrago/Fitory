package com.fitory.payment.infra.temporal;

import com.fitory.payment.application.PaymentOutcome;
import com.fitory.payment.application.PaymentService;
import com.fitory.payment.application.RefundRejectedException;
import io.temporal.activity.Activity;
import io.temporal.failure.ApplicationFailure;
import io.temporal.spring.boot.ActivityImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@ActivityImpl(taskQueues = "payment")
public class PaymentActivitiesImpl implements PaymentActivities {

    private static final Logger log = LoggerFactory.getLogger(PaymentActivitiesImpl.class);
    private static final int ALERT_ATTEMPT = 5;

    private final PaymentService service;

    public PaymentActivitiesImpl(PaymentService service) {
        this.service = service;
    }

    @Override
    public PaymentResult requestPayment(RequestPaymentCommand command) {
        PaymentOutcome outcome = service.pay(command.orderId(), command.amount());
        return new PaymentResult(outcome.approved(), outcome.declineReason());
    }

    /** 결제 취소는 끝날 때까지 재시도된다. 오래 실패하면 사람이 볼 수 있게 ERROR로 남긴다. */
    @Override
    public void cancelPayment(long orderId) {
        int attempt = Activity.getExecutionContext().getInfo().getAttempt();
        if (attempt >= ALERT_ATTEMPT) {
            log.error("결제 취소를 {}번째 시도합니다. 주문 {}", attempt, orderId);
        }
        service.cancel(orderId);
    }

    /** 취소 워크플로가 부른다. 끝날 때까지 재시도되지만, 기록과 맞지 않는 요청은 재시도해도 같으므로 바로 실패시킨다. */
    @Override
    public void refundPayment(RefundPaymentCommand command) {
        int attempt = Activity.getExecutionContext().getInfo().getAttempt();
        if (attempt >= ALERT_ATTEMPT) {
            log.error("환불을 {}번째 시도합니다. 취소 {}", attempt, command.cancellationId());
        }
        try {
            service.refund(command.cancellationId(), command.orderId(), command.amount());
        } catch (RefundRejectedException e) {
            log.error("환불을 거부했습니다. 취소 {}: {}", command.cancellationId(), e.getMessage());
            throw ApplicationFailure.newNonRetryableFailure(e.getMessage(), "RefundRejected");
        }
    }
}
