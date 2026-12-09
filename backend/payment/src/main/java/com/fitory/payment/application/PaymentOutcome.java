package com.fitory.payment.application;

import com.fitory.payment.domain.Payment;
import com.fitory.payment.domain.PaymentStatus;

public record PaymentOutcome(boolean approved, String declineReason) {

    public static PaymentOutcome of(Payment p) {
        if (p.isApproved()) {
            return new PaymentOutcome(true, null);
        }
        String reason = p.getStatus() == PaymentStatus.CANCELLED_BEFORE_PAY ? "CANCELLED" : p.getFailureReason();
        return new PaymentOutcome(false, reason);
    }
}
