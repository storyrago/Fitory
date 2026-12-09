package com.fitory.order.infra;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("fitory.outbox")
public record OutboxProperties(Duration publishDelay, int batchSize, Duration sendTimeout, Duration retention,
                               Duration cleanupDelay) {
}
