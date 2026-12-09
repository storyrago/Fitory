package com.fitory.payment.application;

import com.fitory.payment.domain.Payment;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * 결제와 결제 취소. 같은 주문에 대해 여러 번 불려도 결과가 같다(Temporal이 액티비티를 다시 실행할 수 있다).
 * 결제 흉내의 지연을 기다리는 동안 DB 연결과 잠금을 잡지 않는다.
 */
@Service
public class PaymentService {

    private final PaymentLedger ledger;
    private final PaymentGateway gateway;

    public PaymentService(PaymentLedger ledger, PaymentGateway gateway) {
        this.ledger = ledger;
        this.gateway = gateway;
    }

    public PaymentOutcome pay(long orderId, int amount) {
        Optional<Payment> done = ledger.find(orderId);
        if (done.isPresent()) {
            return PaymentOutcome.of(done.get());
        }
        ChargeResult charged = gateway.charge(orderId, amount);
        // 기다리는 사이 취소가 먼저 기록되었으면 그 기록을 따른다. 실제 결제사라면 여기서 승인 취소를 요청해야 한다
        return PaymentOutcome.of(ledger.record(orderId, amount, charged));
    }

    public void cancel(long orderId) {
        ledger.cancel(orderId);
    }

    /** 부분 환불. 흉내라 기록만 남긴다. 실제 결제사라면 기록이 새로 생긴 경우에만 부분 취소 API를 부른다. */
    public boolean refund(long cancellationId, long orderId, int amount) {
        return ledger.refund(cancellationId, orderId, amount);
    }
}
