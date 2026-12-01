package com.fitory.payment.application;

import com.fitory.payment.domain.Payment;
import com.fitory.payment.domain.PaymentRepository;
import com.fitory.payment.domain.PaymentStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 결제 기록을 읽고 쓰는 트랜잭션 경계.
 * PaymentService는 결제 흉내의 지연을 트랜잭션 밖에서 기다리고, 기록할 때만 이 클래스를 부른다.
 */
@Component
public class PaymentLedger {

    private final PaymentRepository payments;
    private final Clock clock;

    public PaymentLedger(PaymentRepository payments, Clock clock) {
        this.payments = payments;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<Payment> find(long orderId) {
        return payments.findById(orderId);
    }

    /** 결과를 기록한다. 그 사이 취소가 먼저 기록되었으면 그 기록을 돌려준다. */
    @Transactional
    public Payment record(long orderId, int amount, ChargeResult result) {
        PaymentStatus status = result.approved() ? PaymentStatus.PAID : PaymentStatus.DECLINED;
        payments.insertIfAbsent(orderId, amount, status.name(), result.declineReason(), clock.instant());
        return payments.findById(orderId).orElseThrow();
    }

    /** 결제된 것은 환불한다. 기록이 없으면 "먼저 도착"으로 기록해 뒤늦게 끝나는 결제를 막는다. */
    @Transactional
    public void cancel(long orderId) {
        Instant now = clock.instant();
        if (payments.insertIfAbsent(orderId, null, PaymentStatus.CANCELLED_BEFORE_PAY.name(), null, now) == 1) {
            return;
        }
        payments.findForUpdate(orderId).orElseThrow().refund(now);
    }
}
