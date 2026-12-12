package com.fitory.size.infra.kafka;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 후기 핏 이벤트가 기준 옷보다 먼저 왔을 때(FitTargetMissingException)의 재시도.
 * initialInterval부터 두 배씩 maxInterval까지 늘려 maxRetries번 하고, 그래도 없으면 DLT로 보낸다.
 */
@ConfigurationProperties("size.events.fit-target-retry")
public record FitTargetRetryProperties(Duration initialInterval, Duration maxInterval, int maxRetries) {

    public FitTargetRetryProperties {
        if (initialInterval == null || initialInterval.isZero() || initialInterval.isNegative()) {
            throw new IllegalArgumentException("재시도 간격은 0보다 커야 합니다: " + initialInterval);
        }
        if (maxInterval == null || maxInterval.compareTo(initialInterval) < 0) {
            throw new IllegalArgumentException("최대 간격은 처음 간격보다 작을 수 없습니다: " + maxInterval);
        }
        if (maxInterval.compareTo(UnavailableRetryProperties.MAX_INTERVAL_LIMIT) > 0) {
            throw new IllegalArgumentException("최대 간격은 "
                    + UnavailableRetryProperties.MAX_INTERVAL_LIMIT + " 이하여야 합니다: " + maxInterval);
        }
        if (maxRetries < 1) {
            throw new IllegalArgumentException("재시도 횟수는 1 이상이어야 합니다: " + maxRetries);
        }
    }
}
