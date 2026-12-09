package com.fitory.payment.application;

import com.fitory.payment.domain.Payment;
import com.fitory.payment.domain.PaymentRepository;
import com.fitory.payment.domain.PaymentStatus;
import com.fitory.payment.domain.Refund;
import com.fitory.payment.domain.RefundRepository;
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
    private final RefundRepository refunds;
    private final Clock clock;

    public PaymentLedger(PaymentRepository payments, RefundRepository refunds, Clock clock) {
        this.payments = payments;
        this.refunds = refunds;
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

    /**
     * 취소 건 하나만큼 환불을 기록한다. 결제 행을 먼저 잠가 같은 주문의 다른 취소 건과 동시에 합계를 검사하지 않는다.
     * 잠근 뒤 기록을 확인하므로 같은 취소 번호가 두 번 와도 한 번만 환불한다.
     */
    @Transactional
    public boolean refund(long cancellationId, long orderId, int amount) {
        Payment payment = payments.findForUpdate(orderId)
                .orElseThrow(() -> new RefundRejectedException("결제 기록이 없습니다: 주문 " + orderId));
        if (refunds.existsById(cancellationId)) {
            return false;
        }
        if (payment.getStatus() != PaymentStatus.PAID) {
            throw new RefundRejectedException("결제된 주문이 아닙니다: 주문 " + orderId + " " + payment.getStatus());
        }
        if (amount <= 0) {
            throw new RefundRejectedException("환불액은 1원 이상이어야 합니다: 취소 " + cancellationId);
        }
        long refunded = refunds.sumAmountByOrderId(orderId);
        if (refunded + amount > payment.getAmount()) {
            throw new RefundRejectedException("결제액보다 많이 환불할 수 없습니다: 주문 " + orderId
                    + " 결제 " + payment.getAmount() + " 환불 " + refunded + " 요청 " + amount);
        }
        refunds.save(Refund.of(cancellationId, orderId, amount, clock.instant()));
        return true;
    }
}
