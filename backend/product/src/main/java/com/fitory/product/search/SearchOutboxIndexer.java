package com.fitory.product.search;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 아웃박스에 적힌 상품의 지금 값을 색인에 덮어쓴다. 바뀐 값이 아니라 번호만 적혀 있으므로 같은 상품을 두 번 처리하거나
 * 순서가 바뀌어도 결과가 같다. product는 한 대만 뜬다고 본다.
 *
 * <p>OpenSearch를 기다리는 동안 DB 연결을 잡지 않도록 트랜잭션으로 묶지 않는다.
 */
@Component
class SearchOutboxIndexer {

    /** 재색인이나 다른 스레드의 작업이 돌고 있어 이번에는 처리하지 못했다. 처리할 줄이 없다는 뜻이 아니다. */
    static final int BUSY = -1;

    private static final Logger log = LoggerFactory.getLogger(SearchOutboxIndexer.class);
    private static final Duration FIRST_RETRY = Duration.ofSeconds(1);
    private static final Duration MAX_RETRY = Duration.ofSeconds(30);

    private record Pending(UUID id, long productId) {}

    private final JdbcClient jdbc;
    private final ProductDocumentReader documents;
    private final OpenSearchClient openSearch;
    private final IndexRebuilder rebuilder;
    private final SearchProperties properties;
    private final Clock clock;

    // run()만 쓴다. 예약 실행은 겹치지 않지만 스레드는 바뀔 수 있다
    private volatile Instant nextAttempt = Instant.MIN;
    private volatile Duration retryDelay = FIRST_RETRY;

    SearchOutboxIndexer(JdbcClient jdbc, ProductDocumentReader documents, OpenSearchClient openSearch,
                        IndexRebuilder rebuilder, SearchProperties properties, Clock clock) {
        this.jdbc = jdbc;
        this.documents = documents;
        this.openSearch = openSearch;
        this.rebuilder = rebuilder;
        this.properties = properties;
        this.clock = clock;
    }

    /** 남은 줄이 없을 때까지 이어서 한다. 실패하면 다시 하는 간격을 1초부터 두 배씩, 최대 30초까지 늘린다. */
    @Scheduled(fixedDelayString = "${fitory.search.sync-delay}", initialDelayString = "${fitory.search.sync-delay}")
    void run() {
        if (!properties.jobsEnabled() || clock.instant().isBefore(nextAttempt)) {
            return;
        }
        try {
            int done;
            do {
                done = indexPending();
            } while (done > 0);
            if (done != BUSY) {
                nextAttempt = Instant.MIN;
                retryDelay = FIRST_RETRY;
            }
        } catch (SearchUnavailableException e) {
            log.warn("검색 색인에 반영하지 못했습니다. {}초 뒤에 다시 합니다: {}", retryDelay.toSeconds(), e.getMessage());
            postpone();
        } catch (RuntimeException e) {
            log.error("검색 색인에 반영하다 예상하지 못한 오류가 났습니다. {}초 뒤에 다시 합니다", retryDelay.toSeconds(), e);
            postpone();
        }
    }

    private void postpone() {
        nextAttempt = clock.instant().plus(retryDelay);
        Duration doubled = retryDelay.multipliedBy(2);
        retryDelay = doubled.compareTo(MAX_RETRY) > 0 ? MAX_RETRY : doubled;
    }

    /**
     * 한 묶음을 처리하고 지운 줄 수를 돌려준다. 재색인과 겹치면 {@link #BUSY}.
     * OpenSearch에 닿지 않거나 인덱스가 없으면 {@link SearchUnavailableException}이고 줄은 그대로 남는다.
     */
    int indexPending() {
        AtomicInteger deleted = new AtomicInteger();
        boolean ran = rebuilder.runExclusively(() -> deleted.set(indexBatch()));
        return ran ? deleted.get() : BUSY;
    }

    private int indexBatch() {
        List<Pending> rows = jdbc.sql("""
                        SELECT id, product_id FROM product_search_outbox
                        WHERE failed_at IS NULL ORDER BY created_at LIMIT ?""")
                .param(properties.syncBatchSize())
                .query((rs, n) -> new Pending(rs.getObject("id", UUID.class), rs.getLong("product_id")))
                .list();
        if (rows.isEmpty()) {
            return 0;
        }
        // 줄을 읽은 뒤에 값을 읽는다. 그래야 읽은 줄이 알리는 변경이 모두 들어 있다
        Set<Long> missing = new HashSet<>(rows.stream().map(Pending::productId).toList());
        List<ProductDocument> upserts = documents.findByIds(List.copyOf(missing));
        upserts.forEach(document -> missing.remove(document.productId()));

        Map<Long, String> rejected = openSearch.bulk(OpenSearchClient.ALIAS, upserts, missing).rejected();

        rejected.forEach((productId, error) -> markFailed(rows, productId, error));
        // 처음 읽은 줄만 지운다. 그 사이 생긴 줄은 남아 다음에 처리된다
        List<UUID> done = rows.stream().filter(row -> !rejected.containsKey(row.productId())).map(Pending::id)
                .toList();
        return done.isEmpty() ? 0
                : jdbc.sql("DELETE FROM product_search_outbox WHERE id IN (:ids)").param("ids", done).update();
    }

    /** 시각은 재색인이 줄을 지울 때 견주는 것과 같은 DB 시계로 적는다. */
    private void markFailed(List<Pending> rows, long productId, String error) {
        log.warn("OpenSearch가 상품 {}을 받지 않았습니다. 다음 전체 재색인에서 다시 넣습니다: {}", productId, error);
        jdbc.sql("UPDATE product_search_outbox SET failed_at = clock_timestamp(), error = :error WHERE id IN (:ids)")
                .param("error", error)
                .param("ids", rows.stream().filter(row -> row.productId() == productId).map(Pending::id).toList())
                .update();
    }
}
