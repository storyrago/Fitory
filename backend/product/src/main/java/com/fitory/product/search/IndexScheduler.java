package com.fitory.product.search;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 뜰 때와 그 뒤 check-interval마다 색인이 쓸 만한지 확인하고, 아니면 전체 재색인을 뒤에서 시작한다.
 * 정해진 시각에 돌리지 않는다.
 */
@Component
class IndexScheduler {

    private static final Logger log = LoggerFactory.getLogger(IndexScheduler.class);
    private static final Duration FIRST_RETRY = Duration.ofSeconds(30);
    private static final Duration MAX_RETRY = Duration.ofMinutes(30);

    private enum State { UP_TO_DATE, REBUILD_NEEDED, UNREACHABLE }

    private final OpenSearchClient openSearch;
    private final IndexRebuilder rebuilder;
    private final SearchProperties properties;
    private final Clock clock;

    // 시작한 뒤에도 색인이 여전히 없으면 실패한 것이다. 시작한 시각부터 잰다
    private Instant nextAttempt = Instant.MIN;
    private Duration retryDelay = FIRST_RETRY;

    IndexScheduler(OpenSearchClient openSearch, IndexRebuilder rebuilder, SearchProperties properties, Clock clock) {
        this.openSearch = openSearch;
        this.rebuilder = rebuilder;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${fitory.search.check-interval}", initialDelay = 0)
    void run() {
        if (properties.jobsEnabled()) {
            check();
        }
    }

    /** 다시 만들어야 하면 시작한다. 실패가 이어지면 다시 하는 간격을 30초부터 두 배씩, 최대 30분까지 늘린다. */
    synchronized void check() {
        State state = state();
        if (state == State.UP_TO_DATE) {
            nextAttempt = Instant.MIN;
            retryDelay = FIRST_RETRY;
            return;
        }
        Instant now = clock.instant();
        if (state == State.UNREACHABLE || now.isBefore(nextAttempt) || !rebuilder.start()) {
            return;
        }
        nextAttempt = now.plus(retryDelay);
        Duration doubled = retryDelay.multipliedBy(2);
        retryDelay = doubled.compareTo(MAX_RETRY) > 0 ? MAX_RETRY : doubled;
    }

    /** 별칭이 없거나 구조 버전이 코드와 다르면 true. OpenSearch에 닿지 않으면 false. */
    boolean needsRebuild() {
        return state() == State.REBUILD_NEEDED;
    }

    private State state() {
        try {
            Optional<IndexInfo> current = openSearch.current();
            return current.isPresent() && current.get().schemaVersion() == IndexDefinition.SCHEMA_VERSION
                    ? State.UP_TO_DATE : State.REBUILD_NEEDED;
        } catch (SearchUnavailableException e) {
            log.warn("OpenSearch에 닿지 않아 색인을 확인하지 못했습니다: {}", e.getMessage());
            return State.UNREACHABLE;
        }
    }
}
