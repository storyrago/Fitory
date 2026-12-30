package com.fitory.product.search;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.OpenSearchIntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class SalesWindowRollerTest extends OpenSearchIntegrationTest {

    /** 서울은 12월 30일 00:30, UTC는 아직 29일이다. */
    private static final Clock TODAY = Clock.fixed(Instant.parse("2026-12-29T15:30:00Z"), ZoneOffset.UTC);
    private static final Clock YESTERDAY = Clock.fixed(Instant.parse("2026-12-28T15:30:00Z"), ZoneOffset.UTC);

    @Autowired TransactionTemplate tx;
    @Autowired DictionaryReader dictionary;

    private long brandId;

    @BeforeEach
    void setUp() {
        brandId = brand("노던");
        processedDate("2026-12-29");
    }

    @Test
    void 기간에서_빠지는_날에_팔린_상품만_적는다() {
        long a = soldOn("2026-11-30");
        soldOn("2026-12-01");
        soldOn("2026-11-29");
        soldOn();
        clearOutbox();

        assertThat(roller(true).roll()).isEqualTo(1);

        assertThat(outbox()).containsExactly(a);
        assertThat(processedDate()).isEqualTo("2026-12-30");
    }

    @Test
    void 며칠_꺼져_있었으면_그_사이_빠진_날을_모두_처리한다() {
        processedDate("2026-12-27");
        soldOn("2026-11-27");
        long first = soldOn("2026-11-28");
        long middle = soldOn("2026-11-29");
        long last = soldOn("2026-11-30");
        long all = soldOn("2026-11-28", "2026-11-29", "2026-11-30");
        soldOn("2026-12-01");
        clearOutbox();

        assertThat(roller(true).roll()).isEqualTo(4);

        // 여러 날 팔린 상품도 한 번만 적는다
        assertThat(outbox()).containsExactly(first, middle, last, all);
    }

    @Test
    void 같은_날_다시_부르면_0이다() {
        soldOn("2026-11-30");
        clearOutbox();
        SalesWindowRoller roller = roller(true);
        roller.roll();

        assertThat(roller.roll()).isZero();

        assertThat(outbox()).hasSize(1);
    }

    @Test
    void 처리한_날짜가_오늘보다_뒤면_날짜를_되돌리지_않는다() {
        processedDate("2026-12-31");

        assertThat(roller(true).roll()).isZero();

        assertThat(processedDate()).isEqualTo("2026-12-31");
    }

    @Test
    void 꺼_두면_run이_아무것도_하지_않는다() {
        roller(false).run();
        assertThat(processedDate()).isEqualTo("2026-12-29");

        roller(true).run();
        assertThat(processedDate()).isEqualTo("2026-12-30");
    }

    @Test
    void 색인까지_마치면_판매량이_줄어_있다() {
        long a = soldOn("2026-11-30");
        IndexRebuilder rebuilder = new IndexRebuilder(openSearch, new ProductDocumentReader(jdbc, YESTERDAY),
                dictionary, jdbc, properties(true), YESTERDAY);
        try {
            rebuilder.rebuild();
            clearOutbox();
            assertThat(indexedSales(a)).isEqualTo(5);

            roller(true).roll();
            new SearchOutboxIndexer(jdbc, new ProductDocumentReader(jdbc, TODAY), openSearch, rebuilder,
                    properties(true), TODAY).indexPending();

            assertThat(indexedSales(a)).isZero();
        } finally {
            rebuilder.stop();
        }
    }

    private SalesWindowRoller roller(boolean jobsEnabled) {
        return new SalesWindowRoller(jdbc, tx, properties(jobsEnabled), TODAY);
    }

    private static SearchProperties properties(boolean jobsEnabled) {
        return new SearchProperties("", Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofSeconds(30),
                jobsEnabled, Duration.ofSeconds(1), 500, 1000, Duration.ofSeconds(30));
    }

    /** 이 날짜들에 5개씩 팔린 상품을 만든다. */
    private long soldOn(String... dates) {
        long id = product(brandId, "TOP", "SHIRT", "셔츠", 50000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        // 사이즈 번호와 상품 번호를 어긋나게 한다
        variant(id, "M", 1, 10, Map.of());
        long variantId = variant(id, "L", 2, 10, Map.of());
        for (String date : dates) {
            sales(variantId, date, 5);
        }
        return id;
    }

    private void processedDate(String date) {
        jdbc.sql("UPDATE product_search_sales_window SET processed_date = ?::date").param(date).update();
    }

    private String processedDate() {
        return jdbc.sql("SELECT processed_date FROM product_search_sales_window").query(LocalDate.class).single()
                .toString();
    }

    private void clearOutbox() {
        jdbc.sql("DELETE FROM product_search_outbox").update();
    }

    private List<Long> outbox() {
        return jdbc.sql("SELECT product_id FROM product_search_outbox ORDER BY product_id").query(Long.class).list();
    }

    private int indexedSales(long id) {
        openSearch.refresh(OpenSearchClient.ALIAS);
        return openSearch.search(Map.of("query", Map.of("term", Map.of("product_id", id))))
                .path("hits").path("hits").get(0).path("_source").path("sales_30d").asInt();
    }
}
