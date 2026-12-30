package com.fitory.product.search;

import com.fitory.product.domain.BusinessTime;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * 모든 상품으로 새 인덱스를 만들고 별칭을 한 번에 바꾼다. 만드는 동안 검색은 옛 인덱스로 계속된다.
 *
 * <p>색인 작업과 겹치면 재색인이 읽은 옛 값이 더 새로운 값을 덮어쓸 수 있다. 그래서 둘은 잠금 하나를 함께 쓴다.
 */
@Component
public class IndexRebuilder {

    private static final Logger log = LoggerFactory.getLogger(IndexRebuilder.class);
    private static final DateTimeFormatter CREATED_AT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").withZone(BusinessTime.ZONE);

    private final OpenSearchClient openSearch;
    private final ProductDocumentReader documents;
    private final DictionaryReader dictionary;
    private final JdbcClient jdbc;
    private final SearchProperties properties;
    private final Clock clock;

    private final ReentrantLock lock = new ReentrantLock();
    /** 재색인이 도는 중이거나 잠금을 기다리는 중이다. */
    private final AtomicBoolean rebuilding = new AtomicBoolean();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("search-rebuild").daemon().factory());

    IndexRebuilder(OpenSearchClient openSearch, ProductDocumentReader documents, DictionaryReader dictionary,
                   JdbcClient jdbc, SearchProperties properties, Clock clock) {
        this.openSearch = openSearch;
        this.documents = documents;
        this.dictionary = dictionary;
        this.jdbc = jdbc;
        this.properties = properties;
        this.clock = clock;
    }

    /** 끝날 때까지 기다린다. 실패하면 예외를 던지고 옛 인덱스는 그대로 남는다. */
    public void rebuild() {
        if (!rebuilding.compareAndSet(false, true)) {
            throw new IllegalStateException("이미 재색인하고 있습니다.");
        }
        runRebuild();
    }

    /** 뒤에서 시작하고 바로 돌아온다. 이미 돌고 있으면 false. 실패는 로그로 남긴다. */
    public boolean start() {
        if (!rebuilding.compareAndSet(false, true)) {
            return false;
        }
        try {
            executor.execute(() -> {
                try {
                    runRebuild();
                } catch (RuntimeException e) {
                    log.error("검색 재색인에 실패했습니다. 별칭이 있으면 그 인덱스로 검색을 계속합니다", e);
                }
            });
        } catch (RuntimeException e) {
            rebuilding.set(false); // 서버가 꺼지는 중이라 받아 주지 않았다
            throw e;
        }
        return true;
    }

    /** 재색인과 겹치지 않게 실행한다. 재색인이나 다른 스레드의 작업이 돌고 있으면 실행하지 않고 false. */
    public boolean runExclusively(Runnable work) {
        // 재색인이 잠금을 기다리고 있으면 양보한다. 색인 작업이 이어져도 재색인이 밀리지 않는다
        if (rebuilding.get() || !lock.tryLock()) {
            return false;
        }
        try {
            work.run();
            return true;
        } finally {
            lock.unlock();
        }
    }

    @PreDestroy
    void stop() {
        executor.shutdownNow();
    }

    /** rebuilding을 true로 바꾼 쪽만 부른다. */
    private void runRebuild() {
        try {
            lock.lock(); // 처리 중인 색인 묶음이 끝나기를 기다린다
            try {
                createAndSwitch();
            } finally {
                lock.unlock();
            }
        } finally {
            rebuilding.set(false);
        }
    }

    private void createAndSwitch() {
        long startedAt = System.nanoTime();
        OffsetDateTime startedAtInDb = jdbc.sql("SELECT clock_timestamp()").query(OffsetDateTime.class).single();
        String index = OpenSearchClient.ALIAS + "-" + CREATED_AT.format(clock.instant());
        // 여기서 실패하면 지우지 않는다. 같은 이름이 이미 있어서 실패했다면 남의 인덱스를 지우게 된다
        openSearch.createIndex(index, IndexDefinition.body(dictionary.words()));
        try {
            long read = copyAll(index);
            openSearch.refresh(index);
            long indexed = openSearch.count(index);
            if (indexed != read) {
                throw new IllegalStateException("읽은 상품은 " + read + "개인데 색인한 문서는 " + indexed + "개입니다.");
            }
            openSearch.pointAlias(index);
            deleteFailedBefore(startedAtInDb);
            log.info("검색 색인을 새로 만들었습니다: {}, 상품 {}개, {}ms", index, read,
                    (System.nanoTime() - startedAt) / 1_000_000);
        } catch (RuntimeException e) {
            discard(index);
            throw e;
        }
    }

    /** 색인 작업에서 거부됐던 상품도 이번에 들어갔다. 지우지 못해도 재색인은 이미 성공했다. 남은 줄은 다음 재색인이 지운다. */
    private void deleteFailedBefore(OffsetDateTime startedAt) {
        try {
            jdbc.sql("DELETE FROM product_search_outbox WHERE failed_at < ?").param(startedAt).update();
        } catch (RuntimeException e) {
            log.warn("거부됐던 상품의 아웃박스 줄을 지우지 못했습니다: {}", e.getMessage());
        }
    }

    /** 묶음마다 따로 읽는다. 읽는 동안 바뀐 상품은 재색인이 끝난 뒤 색인 작업이 반영한다. */
    private long copyAll(String index) {
        long read = 0;
        long lastId = 0;
        while (true) {
            List<ProductDocument> batch = documents.findAfter(lastId, properties.rebuildBatchSize());
            if (batch.isEmpty()) {
                return read;
            }
            BulkResult result = openSearch.bulk(index, batch, List.of());
            if (!result.rejected().isEmpty()) {
                throw new IllegalStateException("OpenSearch가 받지 않은 상품이 있습니다: " + result.rejected());
            }
            read += batch.size();
            lastId = batch.getLast().productId();
        }
    }

    /** 별칭이 이미 이 인덱스를 가리키면(옮긴 뒤 응답만 놓친 경우) 지우지 않는다. 남은 인덱스는 다음 재색인이 지운다. */
    private void discard(String index) {
        try {
            if (openSearch.current().filter(current -> current.name().equals(index)).isEmpty()) {
                openSearch.deleteIndex(index);
            }
        } catch (RuntimeException e) {
            log.warn("만들다 만 인덱스를 지우지 못했습니다: {}, {}", index, e.getMessage());
        }
    }
}
