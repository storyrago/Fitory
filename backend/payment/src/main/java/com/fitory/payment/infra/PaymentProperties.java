package com.fitory.payment.infra;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("fitory.payment")
public record PaymentProperties(Duration delayMin, Duration delayMax, double failureRate) {

    public PaymentProperties {
        if (failureRate < 0 || failureRate > 1) {
            throw new IllegalArgumentException("결제 실패 확률은 0~1이어야 합니다: " + failureRate);
        }
        if (delayMin.isNegative() || delayMax.isNegative() || delayMin.compareTo(delayMax) > 0) {
            throw new IllegalArgumentException("결제 지연 범위가 올바르지 않습니다: " + delayMin + " ~ " + delayMax);
        }
    }
}
