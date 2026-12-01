package com.fitory.payment.support;

import com.fitory.payment.application.ChargeResult;
import com.fitory.payment.application.PaymentGateway;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** 테스트가 결과, 호출 횟수, 멈춤을 정하는 결제 흉내. 결제 흉내(SimulatedPaymentGateway) 대신 쓰인다. */
public class ControllableGateway implements PaymentGateway {

    @TestConfiguration(proxyBeanMethods = false)
    public static class Config {

        @Bean
        @Primary
        ControllableGateway controllableGateway() {
            return new ControllableGateway();
        }
    }

    private final AtomicInteger calls = new AtomicInteger();
    private volatile ChargeResult next;
    private volatile CountDownLatch gate;
    private volatile CountDownLatch called;

    public ControllableGateway() {
        reset();
    }

    /** 기본은 승인, 멈춤 없음, 호출 0회. */
    public void reset() {
        calls.set(0);
        next = ChargeResult.approved();
        gate = new CountDownLatch(0);
        called = new CountDownLatch(1);
    }

    public void willReturn(ChargeResult result) {
        next = result;
    }

    /** 다음 호출부터 release()까지 charge 안에서 멈춘다. */
    public void hold() {
        gate = new CountDownLatch(1);
    }

    public void release() {
        gate.countDown();
    }

    /** charge가 한 번이라도 불릴 때까지 기다린다. */
    public boolean awaitCalled(long timeout, TimeUnit unit) throws InterruptedException {
        return called.await(timeout, unit);
    }

    public int calls() {
        return calls.get();
    }

    @Override
    public ChargeResult charge(long orderId, int amount) {
        calls.incrementAndGet();
        called.countDown();
        try {
            if (!gate.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("테스트가 결제 흉내를 풀어 주지 않았습니다: 주문 " + orderId);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        return next;
    }
}
