package com.fitory.payment.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.payment.application.ChargeResult;
import java.time.Duration;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SimulatedPaymentGatewayTest {

    private SimulatedPaymentGateway gateway(Duration delay, double failureRate) {
        return new SimulatedPaymentGateway(new PaymentProperties(delay, delay, failureRate));
    }

    @Test
    void 실패_확률이_0이면_모두_승인한다() {
        SimulatedPaymentGateway g = gateway(Duration.ZERO, 0);

        assertThat(IntStream.rangeClosed(1, 100).mapToObj(i -> g.charge(i, 59000)))
                .allSatisfy(r -> assertThat(r.approved()).isTrue());
    }

    @Test
    void 실패_확률이_1이면_모두_카드_거절이다() {
        SimulatedPaymentGateway g = gateway(Duration.ZERO, 1);

        assertThat(IntStream.rangeClosed(1, 100).mapToObj(i -> g.charge(i, 59000)))
                .allSatisfy(r -> {
                    assertThat(r.approved()).isFalse();
                    assertThat(r.declineReason()).isEqualTo("CARD_DECLINED");
                });
    }

    @Test
    void 설정한_지연만큼_기다린다() {
        SimulatedPaymentGateway g = gateway(Duration.ofMillis(200), 0);

        long start = System.nanoTime();
        ChargeResult result = g.charge(1, 59000);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(result.approved()).isTrue();
        assertThat(elapsed).isGreaterThanOrEqualTo(Duration.ofMillis(200));
    }
}
