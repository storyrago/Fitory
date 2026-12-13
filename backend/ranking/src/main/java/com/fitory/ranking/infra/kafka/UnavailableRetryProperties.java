package com.fitory.ranking.infra.kafka;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * product가 응답하지 않을 때(ProductUnavailableException)의 이벤트 재시도.
 * 간격은 initialInterval부터 두 배씩 늘어 maxInterval에서 멈추고, 횟수 제한 없이 product가 살아날 때까지 다시 한다.
 */
@ConfigurationProperties("ranking.events.unavailable-retry")
public record UnavailableRetryProperties(Duration initialInterval, Duration maxInterval) {

    /**
     * 재시도를 기다리는 동안 리스너 스레드는 poll을 하지 못한다. 간격이 max.poll.interval.ms(기본 5분)에 가까우면
     * 브로커가 소비자를 죽은 것으로 보고 파티션을 다시 나눈다. 그래서 넉넉히 짧게 막는다.
     */
    static final Duration MAX_INTERVAL_LIMIT = Duration.ofMinutes(4);

    public UnavailableRetryProperties {
        if (initialInterval == null || initialInterval.isZero() || initialInterval.isNegative()) {
            throw new IllegalArgumentException("재시도 간격은 0보다 커야 합니다: " + initialInterval);
        }
        if (maxInterval == null || maxInterval.compareTo(initialInterval) < 0) {
            throw new IllegalArgumentException("최대 간격은 처음 간격보다 작을 수 없습니다: " + maxInterval);
        }
        if (maxInterval.compareTo(MAX_INTERVAL_LIMIT) > 0) {
            throw new IllegalArgumentException(
                    "최대 간격은 max.poll.interval.ms보다 충분히 짧아야 합니다(" + MAX_INTERVAL_LIMIT + " 이하): " + maxInterval);
        }
    }
}
