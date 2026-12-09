package com.fitory.order.saga;

import io.temporal.activity.ActivityInterface;

/** payment의 결제 액티비티(작업 대기열 payment). payment의 같은 이름 인터페이스와 메서드 이름, 필드 이름이 같아야 한다. */
@ActivityInterface
public interface PaymentActivities {

    PaymentResult requestPayment(RequestPaymentCommand command);

    void cancelPayment(long orderId);

    void refundPayment(RefundPaymentCommand command);
}
