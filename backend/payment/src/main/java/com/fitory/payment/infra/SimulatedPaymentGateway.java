package com.fitory.payment.infra;

import com.fitory.payment.application.ChargeResult;
import com.fitory.payment.application.PaymentGateway;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Component;

/** 실제 결제사 대신 지연과 실패를 흉내 낸다. 보상 흐름이 실제로 실행되게 하려는 것이다. */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {

    private final PaymentProperties props;

    public SimulatedPaymentGateway(PaymentProperties props) {
        this.props = props;
    }

    @Override
    public ChargeResult charge(long orderId, int amount) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        long min = props.delayMin().toMillis();
        long max = props.delayMax().toMillis();
        long delay = min == max ? min : random.nextLong(min, max + 1);
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("결제 대기 중 중단되었습니다: 주문 " + orderId, e);
        }
        return random.nextDouble() < props.failureRate() ? ChargeResult.declined("CARD_DECLINED") : ChargeResult.success();
    }
}
