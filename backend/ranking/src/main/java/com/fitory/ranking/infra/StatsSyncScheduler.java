package com.fitory.ranking.infra;

import com.fitory.ranking.application.RankingProperties;
import com.fitory.ranking.application.StatsSyncService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 서버가 뜨면 바로 한 번 받고, 받은 뒤로는 ranking.sync.interval마다 다시 받는다.
 * 받지 못하면(예: product보다 먼저 떴을 때) interval을 기다리지 않고 ranking.sync.retry-interval 뒤에 다시 받는다.
 */
@Component
@ConditionalOnProperty(name = "ranking.sync.enabled", havingValue = "true", matchIfMissing = true)
public class StatsSyncScheduler {

    private final StatsSyncService sync;
    private final Clock clock;
    private final Duration interval;
    private Instant lastSuccess;

    @Autowired
    public StatsSyncScheduler(StatsSyncService sync, Clock clock, RankingProperties properties) {
        this(sync, clock, properties.sync().interval());
    }

    StatsSyncScheduler(StatsSyncService sync, Clock clock, Duration interval) {
        this.sync = sync;
        this.clock = clock;
        this.interval = interval;
    }

    @Scheduled(fixedDelayString = "${ranking.sync.retry-interval}")
    void run() {
        Instant now = clock.instant();
        if (lastSuccess != null && now.isBefore(lastSuccess.plus(interval))) {
            return;
        }
        if (sync.syncOnce()) {
            lastSuccess = now;
        }
    }
}
