package com.fitory.review.infra;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("review.outbox")
public record OutboxProperties(Duration publishDelay, int batchSize, Duration sendTimeout, Duration retention,
                               Duration cleanupDelay) {
}
