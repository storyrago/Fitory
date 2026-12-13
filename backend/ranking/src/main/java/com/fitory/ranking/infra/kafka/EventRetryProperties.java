package com.fitory.ranking.infra.kafka;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 이벤트 처리 재시도. initialInterval부터 두 배씩, maxInterval에서 멈추며 maxRetries번 다시 한 뒤 DLT로 보낸다.
 * product가 응답하지 않는 경우는 UnavailableRetryProperties를 따른다.
 */
@ConfigurationProperties("ranking.events.retry")
public record EventRetryProperties(Duration initialInterval, Duration maxInterval, int maxRetries) {

    public EventRetryProperties {
        if (initialInterval == null || initialInterval.isZero() || initialInterval.isNegative()) {
            throw new IllegalArgumentException("재시도 간격은 0보다 커야 합니다: " + initialInterval);
        }
        if (maxInterval == null || maxInterval.compareTo(initialInterval) < 0) {
            throw new IllegalArgumentException("최대 간격은 처음 간격보다 작을 수 없습니다: " + maxInterval);
        }
        if (maxInterval.compareTo(UnavailableRetryProperties.MAX_INTERVAL_LIMIT) > 0) {
            throw new IllegalArgumentException("최대 간격은 " + UnavailableRetryProperties.MAX_INTERVAL_LIMIT
                    + " 이하여야 합니다: " + maxInterval);
        }
        if (maxRetries < 0) {
            throw new IllegalArgumentException("재시도 횟수는 0 이상이어야 합니다: " + maxRetries);
        }
    }
}
