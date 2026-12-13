package com.fitory.ranking.infra;

import com.fitory.ranking.application.StatsSyncService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 서버가 뜨면 바로 한 번, 그 뒤로는 앞 동기화가 끝난 때부터 ranking.sync.interval마다 동기화한다. */
@Component
@ConditionalOnProperty(name = "ranking.sync.enabled", havingValue = "true", matchIfMissing = true)
public class StatsSyncScheduler {

    private final StatsSyncService sync;

    public StatsSyncScheduler(StatsSyncService sync) {
        this.sync = sync;
    }

    @Scheduled(fixedDelayString = "${ranking.sync.interval}")
    void run() {
        sync.syncOnce();
    }
}
