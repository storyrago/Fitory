package com.fitory.size.infra.kafka;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 이벤트 처리 재시도. 간격은 initialInterval부터 두 배씩, maxRetries번 다시 한 뒤 DLT로 보낸다.
 * product가 응답하지 않는 경우는 여기가 아니라 UnavailableRetryProperties를 따른다.
 */
@ConfigurationProperties("fitory.kafka.retry")
public record KafkaRetryProperties(Duration initialInterval, int maxRetries) {

    public KafkaRetryProperties {
        if (initialInterval == null || initialInterval.isZero() || initialInterval.isNegative()) {
            throw new IllegalArgumentException("재시도 간격은 0보다 커야 합니다: " + initialInterval);
        }
        if (maxRetries < 0) {
            throw new IllegalArgumentException("재시도 횟수는 0 이상이어야 합니다: " + maxRetries);
        }
    }
}
