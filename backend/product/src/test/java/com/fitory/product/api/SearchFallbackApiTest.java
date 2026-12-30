package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fitory.product.application.ProductListResult;
import com.fitory.product.application.ProductQueryService;
import com.fitory.product.application.WishService;
import com.fitory.product.domain.ProductQueryRepository;
import com.fitory.product.search.OpenSearchClient;
import com.fitory.product.search.ProductSearcher;
import com.fitory.product.search.ProductSearcher.SearchPage;
import com.fitory.product.search.SearchProperties;
import com.fitory.product.search.SearchUnavailableException;
import com.fitory.product.support.OpenSearchIntegrationTest;
import com.fitory.product.support.TestClient;
import com.fitory.product.support.TestClient.Res;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/** OpenSearch를 쓸 수 없으면 PostgreSQL 검색으로 답하고, 기다리는 동안에도 다른 기능이 된다. */
// OpenSearchProductSearchApiTest와 설정을 같게 두어 스프링 컨텍스트(와 컨테이너)를 함께 쓴다
@MockitoSpyBean(types = OpenSearchClient.class)
class SearchFallbackApiTest extends OpenSearchIntegrationTest {

    private static final int WAITING_SEARCHES = 20;

    @Autowired
    SearchProperties properties;

    private long linenShirt;

    @BeforeEach
    void setUp() {
        long brand = brand("노던");
        linenShirt = product(brand, "TOP", "SHIRT", "린넨 셔츠", 50000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        product(brand, "TOP", "SHIRT", "코튼 셔츠", 50000, 0, "ON_SALE", "2026-01-02T00:00:00Z");
    }

    @Test
    void OpenSearch가_요청을_거절해도_PostgreSQL로_찾는다() {
        doThrow(new IllegalStateException("400 Bad Request")).when(openSearch).search(any());

        assertFoundByPostgres(client.get(path("린넨 셔츠", "")));
    }

    @Test
    void 닿지_않거나_별칭이_없으면_PostgreSQL로_찾는다() {
        // 테스트마다 인덱스를 지우므로 지금은 별칭이 없다
        assertThat(openSearch.current()).isEmpty();
        assertFoundByPostgres(client.get(path("린넨 셔츠", "")));

        sendSearchesTo("http://localhost:1");
        assertFoundByPostgres(client.get(path("린넨 셔츠", "")));
    }

    @Test
    void 연결만_받고_답하지_않아도_3초_안에_결과가_나온다() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            sendSearchesTo("http://127.0.0.1:" + silent.getLocalPort());

            long startedAt = System.nanoTime();
            Res r = client.get(path("린넨 셔츠", ""));

            assertThat(Duration.ofNanos(System.nanoTime() - startedAt))
                    .isBetween(Duration.ofMillis(900), Duration.ofSeconds(3));
            assertFoundByPostgres(r);
        }
    }

    @Test
    void 답을_기다리는_검색이_20개_있어도_찜이_된다() throws Exception {
        CountDownLatch waiting = new CountDownLatch(WAITING_SEARCHES);
        CountDownLatch release = new CountDownLatch(1);
        doAnswer(call -> {
            waiting.countDown();
            release.await(20, TimeUnit.SECONDS);
            throw new SearchUnavailableException("응답 없음");
        }).when(openSearch).search(any());

        try (ExecutorService users = Executors.newFixedThreadPool(WAITING_SEARCHES)) {
            List<Future<Res>> searches = new ArrayList<>();
            try {
                for (int i = 0; i < WAITING_SEARCHES; i++) {
                    // 별점순은 OpenSearch를 부르기 전에 DB에서 기준값을 읽는다. 그 연결도 놓아야 한다
                    String sort = i % 2 == 0 ? "" : "&sort=rating_desc";
                    searches.add(users.submit(() -> new TestClient(port()).get(path("린넨 셔츠", sort))));
                }
                // DB 연결(10개)을 잡은 채 기다리면 20개가 모두 여기까지 오지 못한다
                assertThat(waiting.await(5, TimeUnit.SECONDS)).isTrue();

                long startedAt = System.nanoTime();
                Res wish = clientFor(3).put("/api/products/" + linenShirt + "/wish");

                assertThat(wish.status()).isEqualTo(200);
                assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofSeconds(1));
            } finally {
                release.countDown();
            }
            for (Future<Res> search : searches) {
                assertFoundByPostgres(search.get(10, TimeUnit.SECONDS));
            }
        }
    }

    @Test
    void PostgreSQL로_찾을_때도_500페이지까지만_넘기고_검색어_없는_목록은_그대로다() {
        ProductQueryRepository repository = mock(ProductQueryRepository.class);
        ProductSearcher searcher = mock(ProductSearcher.class);
        when(searcher.search(any(), any(), any(), anyInt(), anyLong()))
                .thenThrow(new SearchUnavailableException("연결 실패"));
        when(repository.count(any())).thenReturn(20_000L);
        ProductQueryService service = service(repository, searcher);

        ProductListResult last = service.list(null, null, null, null, "린넨", null, "500");
        assertThat(last.totalCount()).isEqualTo(20_000);
        assertThat(last.totalPages()).isEqualTo(500);
        verify(repository).findPage(any(), any(), any(), anyInt(), eq(9_980L));

        ProductListResult over = service.list(null, null, null, null, "린넨", null, "501");
        assertThat(over.items()).isEmpty();
        assertThat(over.totalPages()).isEqualTo(500);
        verify(repository, never()).findPage(any(), any(), any(), anyInt(), eq(10_000L));

        assertThat(service.list(null, "TOP", null, null, null, null, "501").totalPages()).isEqualTo(1_000);
        verify(repository).findPage(any(), any(), any(), anyInt(), eq(10_000L));
    }

    @Test
    void 카드를_읽다_난_오류는_가리지_않는다() {
        ProductQueryRepository repository = mock(ProductQueryRepository.class);
        ProductSearcher searcher = mock(ProductSearcher.class);
        when(searcher.search(any(), any(), any(), anyInt(), anyLong())).thenReturn(new SearchPage(1, List.of(1L)));
        when(repository.findCards(any())).thenThrow(new IllegalStateException("DB 오류"));

        assertThatThrownBy(() -> service(repository, searcher).list(null, null, null, null, "린넨", null, null))
                .hasMessage("DB 오류");
        verify(repository, never()).count(any());
    }

    private static ProductQueryService service(ProductQueryRepository repository, ProductSearcher searcher) {
        return new ProductQueryService(repository, null, null, null, null, mock(WishService.class), searcher);
    }

    /** 검색만 이 주소로 보낸다. 제한 시간은 application.yml의 값 그대로다. */
    private void sendSearchesTo(String url) {
        OpenSearchClient other = new OpenSearchClient(new SearchProperties(url, properties.connectTimeout(),
                properties.readTimeout(), properties.bulkTimeout(), false, properties.syncDelay(),
                properties.syncBatchSize(), properties.rebuildBatchSize(), properties.checkInterval()));
        doAnswer(call -> other.search(call.getArgument(0))).when(openSearch).search(any());
    }

    private void assertFoundByPostgres(Res r) {
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("totalCount").asLong()).isEqualTo(1);
        assertThat(r.body().get("items").get(0).get("id").asLong()).isEqualTo(linenShirt);
    }

    private static String path(String text, String rest) {
        return "/api/products?q=" + URLEncoder.encode(text, StandardCharsets.UTF_8) + rest;
    }
}
