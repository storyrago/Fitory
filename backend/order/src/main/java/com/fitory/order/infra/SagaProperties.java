package com.fitory.order.infra;

import com.fitory.order.saga.SagaTimeouts;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("fitory.saga")
public record SagaProperties(Duration stockTimeout, Duration paymentTimeout, Duration maxRetryInterval,
                             Duration recoveryDelay, Duration startTimeout) {

    public SagaTimeouts toTimeouts() {
        return new SagaTimeouts(stockTimeout.toMillis(), paymentTimeout.toMillis(), maxRetryInterval.toMillis());
    }
}
