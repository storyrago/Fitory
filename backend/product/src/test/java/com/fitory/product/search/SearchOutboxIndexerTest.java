package com.fitory.product.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitory.product.application.PriceChangeService;
import com.fitory.product.application.ReserveLine;
import com.fitory.product.application.ReviewStatsCopyService;
import com.fitory.product.application.StockReservationService;
import com.fitory.product.application.WishService;
import com.fitory.product.application.event.ReviewStatsChangedEvent;
import com.fitory.product.support.OpenSearchIntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SearchOutboxIndexerTest extends OpenSearchIntegrationTest {

    private static final String CREATED = "2026-01-01T00:00:00Z";

    @Autowired SearchOutboxIndexer indexer;
    @Autowired IndexRebuilder rebuilder;
    @Autowired ProductDocumentReader documents;
    @Autowired DictionaryReader dictionary;
    @Autowired Clock clock;
    @Autowired WishService wishes;
    @Autowired PriceChangeService prices;
    @Autowired StockReservationService stock;
    @Autowired ReviewStatsCopyService reviews;

    @Value("${fitory.search.url}")
    String url;

    private long brandId;
    private long productId;

    @BeforeEach
    void setUp() {
        brandId = brand("노던");
        productId = shirt("셔츠1");
    }

    @Test
    void 찜_가격_주문_별점이_바뀌면_색인의_값도_바뀐다() {
        long variantId = variant(productId, "M", 1, 10, Map.of());
        rebuildAndClear();

        wishes.wish(1, productId);
        prices.change(productId, 60000, 50);
        stock.reserve(1, List.of(new ReserveLine(variantId, 2)));
        reviews.apply(new ReviewStatsChangedEvent(UUID.randomUUID(), productId, 3, 13, 1));
        int rows = pendingRows();

        assertThat(rows).isEqualTo(4);
        assertThat(indexer.indexPending()).isEqualTo(rows);
        JsonNode source = source(productId);
        assertThat(List.of(source.path("wish_count").asInt(), source.path("sale_price").asInt(),
                source.path("discount_rate").asInt(), source.path("sales_30d").asInt(),
                source.path("rating_sum").asInt(), source.path("review_count").asInt()))
                .containsExactly(1, 30000, 50, 2, 13, 3);
        assertThat(pendingRows()).isZero();
        assertThat(indexer.indexPending()).isZero();
    }

    @Test
    void 지운_상품은_색인에서도_지운다() {
        long kept = shirt("셔츠2");
        rebuildAndClear();
        jdbc.sql("DELETE FROM product_search WHERE product_id = ?").param(productId).update();
        jdbc.sql("DELETE FROM products WHERE id = ?").param(productId).update();

        assertThat(indexer.indexPending()).isEqualTo(1);

        openSearch.refresh(OpenSearchClient.ALIAS);
        assertThat(openSearch.count(OpenSearchClient.ALIAS)).isEqualTo(1);
        assertThat(source(kept).path("product_id").asLong()).isEqualTo(kept);
        assertThat(pendingRows()).isZero();
    }

    @Test
    void 색인하는_사이에_또_바뀌면_줄이_남고_다음에_마지막_값이_들어간다() {
        rebuildAndClear();
        wishCount(1);
        OpenSearchClient racing = spy(openSearch);
        doAnswer(call -> {
            wishCount(2);
            return call.callRealMethod();
        }).doCallRealMethod().when(racing).bulk(anyString(), any(), any());
        SearchOutboxIndexer indexer = indexer(documents, racing, clock);

        assertThat(indexer.indexPending()).isEqualTo(1);
        assertThat(source(productId).path("wish_count").asInt()).isEqualTo(1);
        assertThat(pendingRows()).isEqualTo(1);

        assertThat(indexer.indexPending()).isEqualTo(1);
        assertThat(source(productId).path("wish_count").asInt()).isEqualTo(2);
        assertThat(pendingRows()).isZero();
    }

    @Test
    void 거부된_상품만_failed_at을_적고_나머지는_반영한다() {
        long other = shirt("셔츠2");
        rebuildAndClear();
        jdbc.sql("UPDATE products SET wish_count = 7").update();
        // 32,766바이트를 넘는 keyword는 OpenSearch가 받지 않는다
        ProductDocument rejected = new ProductDocument(productId, "셔츠 노던", "셔츠", "A".repeat(32_767), "TOP",
                "SHIRT", brandId, 0, 1000, 0, 0, 0, 0, 0);
        ProductDocumentReader broken = spy(documents);
        doReturn(List.of(rejected, documents.findByIds(List.of(other)).getFirst())).when(broken).findByIds(any());

        assertThat(indexer(broken, openSearch, clock).indexPending()).isEqualTo(1);

        assertThat(source(other).path("wish_count").asInt()).isEqualTo(7);
        assertThat(source(productId).path("wish_count").asInt()).isZero();
        Map<String, Object> row = jdbc.sql("SELECT * FROM product_search_outbox").query().singleRow();
        assertThat(row.get("product_id")).isEqualTo(productId);
        assertThat(row.get("failed_at")).isNotNull();
        assertThat((String) row.get("error")).isNotBlank();
        // 거부된 줄은 다시 처리하지 않는다
        assertThat(indexer.indexPending()).isZero();

        rebuilder.rebuild();

        assertThat(rows()).isZero();
        assertThat(source(productId).path("wish_count").asInt()).isEqualTo(7);
    }

    @Test
    void 재색인은_시작하기_전에_거부된_줄만_지운다() {
        jdbc.sql("DELETE FROM product_search_outbox").update();
        jdbc.sql("""
                INSERT INTO product_search_outbox (product_id, failed_at)
                VALUES (1, now() - interval '1 minute'), (2, now() + interval '1 hour'), (3, NULL)""").update();

        rebuilder.rebuild();

        assertThat(jdbc.sql("SELECT product_id FROM product_search_outbox ORDER BY 1").query(Long.class).list())
                .containsExactly(2L, 3L);
    }

    @Test
    void 거부된_줄을_지우지_못해도_재색인은_성공이다() {
        JdbcClient failing = spy(jdbc);
        doThrow(new IllegalStateException("지우기 실패")).when(failing).sql(startsWith("DELETE"));
        IndexRebuilder rebuilder = new IndexRebuilder(openSearch, documents, dictionary, failing, properties(true),
                clock);

        try {
            rebuilder.rebuild();
        } finally {
            rebuilder.stop();
        }

        verify(failing).sql(startsWith("DELETE"));
        assertThat(openSearch.count(OpenSearchClient.ALIAS)).isEqualTo(1);
    }

    @Test
    void 인덱스가_없으면_줄이_그대로_남고_다시_만들면_반영된다() {
        int rows = pendingRows();
        assertThat(rows).isPositive();

        assertThatThrownBy(indexer::indexPending).isInstanceOf(IndexMissingException.class);
        assertThat(pendingRows()).isEqualTo(rows);
        assertThat(openSearch.current()).isEmpty();

        rebuilder.rebuild();
        assertThat(indexer.indexPending()).isEqualTo(rows);
        assertThat(source(productId).path("product_id").asLong()).isEqualTo(productId);
        assertThat(pendingRows()).isZero();
    }

    @Test
    void OpenSearch가_멈췄다_살아나면_밀린_변경이_반영된다() {
        rebuildAndClear();
        wishCount(5);
        OpenSearchClient flaky = spy(openSearch);
        doThrow(new SearchUnavailableException("연결 실패")).doCallRealMethod()
                .when(flaky).bulk(anyString(), any(), any());
        SearchOutboxIndexer indexer = indexer(documents, flaky, clock);

        assertThatThrownBy(indexer::indexPending).isInstanceOf(SearchUnavailableException.class);
        assertThat(pendingRows()).isEqualTo(1);

        assertThat(indexer.indexPending()).isEqualTo(1);
        assertThat(source(productId).path("wish_count").asInt()).isEqualTo(5);
    }

    @Test
    void 사전에_없는_새_브랜드도_재색인_전에_이름으로_찾힌다() {
        rebuildAndClear();
        long id = product(brand("하늘바람"), "TOP", "SHIRT", "셔츠", 50000, 0, "ON_SALE", CREATED);

        assertThat(indexer.indexPending()).isEqualTo(1);

        openSearch.refresh(OpenSearchClient.ALIAS);
        JsonNode hits = openSearch.search(Map.of("query", Map.of("match", Map.of("name_brand",
                Map.of("query", "하늘바람", "operator", "and"))))).path("hits").path("hits");
        assertThat(hits.size()).isEqualTo(1);
        assertThat(hits.get(0).path("_id").asString()).isEqualTo(Long.toString(id));
    }

    @Test
    void 재색인하는_동안에는_못_했다고_알리고_줄을_그대로_둔다() {
        IndexRebuilder busy = mock(IndexRebuilder.class);
        int rows = pendingRows();

        assertThat(new SearchOutboxIndexer(jdbc, documents, openSearch, busy, properties(true), clock).indexPending())
                .isEqualTo(SearchOutboxIndexer.BUSY);

        assertThat(pendingRows()).isEqualTo(rows);
    }

    @Test
    void run은_남은_줄이_없을_때까지_묶음을_이어서_처리한다() {
        shirt("셔츠2");
        shirt("셔츠3");
        rebuilder.rebuild(); // 줄 3개가 남아 있고 묶음은 2개씩이다

        indexer(documents, openSearch, clock).run();

        assertThat(pendingRows()).isZero();
    }

    @Test
    void 실패하면_1초부터_두_배씩_최대_30초를_기다리고_성공하면_처음으로_돌아간다() {
        OpenSearchClient client = mock(OpenSearchClient.class);
        when(client.bulk(anyString(), any(), any())).thenThrow(new SearchUnavailableException("연결 실패"));
        Clock ticking = mock(Clock.class);
        Instant[] now = {Instant.parse("2026-12-30T00:00:00Z")};
        when(ticking.instant()).thenAnswer(call -> now[0]);
        SearchOutboxIndexer indexer = indexer(documents, client, ticking);
        indexer.run();
        int tried = 1;
        verify(client, times(tried)).bulk(anyString(), any(), any());

        for (int seconds : new int[] {1, 2, 4, 8, 16, 30, 30}) {
            now[0] = now[0].plusSeconds(seconds).minusMillis(1);
            indexer.run();
            verify(client, times(tried)).bulk(anyString(), any(), any());

            now[0] = now[0].plusMillis(1);
            indexer.run();
            verify(client, times(++tried)).bulk(anyString(), any(), any());
        }

        doReturn(new BulkResult(Map.of())).doThrow(new SearchUnavailableException("연결 실패"))
                .when(client).bulk(anyString(), any(), any());
        now[0] = now[0].plusSeconds(30);
        indexer.run();
        assertThat(pendingRows()).isZero();
        wishCount(9);
        indexer.run(); // 실패. 다음 시도는 다시 1초 뒤다
        now[0] = now[0].plusSeconds(1);
        indexer.run();
        verify(client, times(tried + 3)).bulk(anyString(), any(), any());
    }

    @Test
    void 꺼_두면_run이_아무것도_하지_않는다() {
        OpenSearchClient client = mock(OpenSearchClient.class);

        new SearchOutboxIndexer(jdbc, documents, client, rebuilder, properties(false), clock).run();

        verify(client, never()).bulk(anyString(), any(), any());
        assertThat(pendingRows()).isPositive();
    }

    private SearchOutboxIndexer indexer(ProductDocumentReader reader, OpenSearchClient client, Clock clock) {
        return new SearchOutboxIndexer(jdbc, reader, client, rebuilder, properties(true), clock);
    }

    /** 묶음은 2개씩이다. */
    private SearchProperties properties(boolean jobsEnabled) {
        return new SearchProperties(url, Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofSeconds(30),
                jobsEnabled, Duration.ofSeconds(1), 2, 1000, Duration.ofSeconds(30));
    }

    private long shirt(String name) {
        return product(brandId, "TOP", "SHIRT", name, 50000, 0, "ON_SALE", CREATED);
    }

    private void wishCount(int count) {
        jdbc.sql("UPDATE products SET wish_count = ? WHERE id = ?").params(count, productId).update();
    }

    /** 지금 상품으로 색인을 만들고 아웃박스를 비운다. */
    private void rebuildAndClear() {
        rebuilder.rebuild();
        jdbc.sql("DELETE FROM product_search_outbox").update();
    }

    private int pendingRows() {
        return jdbc.sql("SELECT count(*) FROM product_search_outbox WHERE failed_at IS NULL")
                .query(Integer.class).single();
    }

    private int rows() {
        return jdbc.sql("SELECT count(*) FROM product_search_outbox").query(Integer.class).single();
    }

    private JsonNode source(long id) {
        return new JsonMapper().readTree(RestClient.create(url).get().uri("/products/_doc/{id}", id)
                .retrieve().body(byte[].class)).path("_source");
    }
}
