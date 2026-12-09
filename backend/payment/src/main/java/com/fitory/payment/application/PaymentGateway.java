package com.fitory.payment.application;

/** 결제사와 닿는 경계. 지금은 흉내만 낸다(SimulatedPaymentGateway). 지연은 이 안에서 일어난다. */
public interface PaymentGateway {

    ChargeResult charge(long orderId, int amount);
}
