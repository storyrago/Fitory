package com.fitory.payment.infra.temporal;

import com.fitory.payment.application.PaymentOutcome;
import com.fitory.payment.application.PaymentService;
import io.temporal.activity.Activity;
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
}
