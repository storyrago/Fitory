package com.fitory.product.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import com.fitory.product.support.OpenSearchIntegrationTest;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class IndexRebuilderTest extends OpenSearchIntegrationTest {

    @Autowired
    ProductDocumentReader documents;

    @Autowired
    DictionaryReader dictionary;

    @Autowired
    Clock clock;

    @Value("${fitory.search.url}")
    String url;

    private final List<IndexRebuilder> created = new ArrayList<>();

    @AfterEach
    void stopRebuilders() {
        created.forEach(IndexRebuilder::stop);
    }

    @Test
    void 모든_상품을_넣고_별칭을_바꾼다() {
        products(3);

        rebuilder(documents, openSearch).rebuild();

        assertThat(openSearch.count("products")).isEqualTo(3);
        IndexInfo current = openSearch.current().orElseThrow();
        assertThat(current.name()).matches("products-\\d{17}");
        assertThat(current.schemaVersion()).isEqualTo(IndexDefinition.SCHEMA_VERSION);
    }

    @Test
    void 상품이_없어도_빈_색인을_만든다() {
        rebuilder(documents, openSearch).rebuild();

        assertThat(openSearch.count("products")).isZero();
    }

    @Test
    void 다시_만들면_새_브랜드가_사전에_들어간다() {
        IndexRebuilder rebuilder = rebuilder(documents, openSearch);
        rebuilder.rebuild();
        String first = openSearch.current().orElseThrow().name();
        assertThat(dictionaryOfCurrentIndex()).doesNotContain("하늘바람");
        brand("하늘바람");

        rebuilder.rebuild();

        assertThat(dictionaryOfCurrentIndex()).contains("하늘바람");
        assertThat(indexNames()).hasSize(1).doesNotContain(first);
    }

    @Test
    void 중간에_실패하면_옛_인덱스가_그대로_남는다() {
        products(3);
        rebuilder(documents, openSearch).rebuild();
        String first = openSearch.current().orElseThrow().name();
        // 두 번째 묶음에서 OpenSearch가 받지 않는 문서(32,766바이트를 넘는 keyword)가 나온다
        ProductDocumentReader broken = spy(documents);
        doReturn(List.of(document(99, "A".repeat(32_767)))).when(broken).findAfter(2L, 2);

        assertThatThrownBy(() -> rebuilder(broken, openSearch).rebuild()).hasMessageContaining("99");

        assertThat(openSearch.current()).map(IndexInfo::name).contains(first);
        assertThat(indexNames()).containsExactly(first);
        assertThat(openSearch.count("products")).isEqualTo(3);
    }

    @Test
    void 문서_수가_읽은_상품_수와_다르면_실패다() {
        // 같은 상품을 두 번 읽으면 문서는 하나다
        ProductDocumentReader duplicated = mock(ProductDocumentReader.class);
        when(duplicated.findAfter(anyLong(), anyInt()))
                .thenReturn(List.of(document(1, "ON_SALE"), document(1, "ON_SALE")))
                .thenReturn(List.of());

        assertThatThrownBy(() -> rebuilder(duplicated, openSearch).rebuild()).isInstanceOf(IllegalStateException.class);

        assertThat(openSearch.current()).isEmpty();
        assertThat(indexNames()).isEmpty();
    }

    @Test
    void 별칭을_옮긴_뒤_응답만_놓쳤으면_새_인덱스를_지우지_않는다() {
        products(1);
        OpenSearchClient lossy = spy(openSearch);
        doAnswer(call -> {
            call.callRealMethod();
            throw new SearchUnavailableException("응답을 받지 못함");
        }).when(lossy).pointAlias(anyString());

        assertThatThrownBy(() -> rebuilder(documents, lossy).rebuild()).isInstanceOf(SearchUnavailableException.class);

        assertThat(openSearch.count("products")).isEqualTo(1);
    }

    @Test
    void 인덱스를_만들지_못하면_아무것도_지우지_않는다() {
        OpenSearchClient client = spy(openSearch);
        doThrow(new IllegalStateException("이미 있는 이름")).when(client).createIndex(anyString(), any());

        assertThatThrownBy(() -> rebuilder(documents, client).rebuild()).hasMessage("이미 있는 이름");

        verify(client, never()).deleteIndex(anyString());
    }

    @Test
    void 재색인하는_동안_runExclusively는_실행하지_않고_false다() throws InterruptedException {
        CountDownLatch reading = new CountDownLatch(1);
        CountDownLatch proceed = new CountDownLatch(1);
        ProductDocumentReader slow = spy(documents);
        doAnswer(call -> {
            reading.countDown();
            proceed.await(10, TimeUnit.SECONDS);
            return call.callRealMethod();
        }).when(slow).findAfter(0L, 2);
        IndexRebuilder rebuilder = rebuilder(slow, openSearch);
        AtomicBoolean ran = new AtomicBoolean();

        assertThat(rebuilder.start()).isTrue();
        assertThat(reading.await(10, TimeUnit.SECONDS)).isTrue();
        try {
            assertThat(rebuilder.runExclusively(() -> ran.set(true))).isFalse();
            assertThat(ran).isFalse();
            assertThat(rebuilder.start()).isFalse();
            assertThatThrownBy(rebuilder::rebuild).isInstanceOf(IllegalStateException.class);
        } finally {
            proceed.countDown();
        }

        await().atMost(Duration.ofSeconds(10)).until(() -> rebuilder.runExclusively(() -> ran.set(true)));
        assertThat(ran).isTrue();
        assertThat(openSearch.current()).isPresent();
    }

    @Test
    void 재색인은_다른_스레드의_작업이_끝날_때까지_기다린다() throws InterruptedException {
        DictionaryReader words = spy(dictionary);
        IndexRebuilder rebuilder = rebuilder(documents, words, openSearch);
        CountDownLatch working = new CountDownLatch(1);
        CountDownLatch proceed = new CountDownLatch(1);
        Thread worker = Thread.ofPlatform().start(() -> rebuilder.runExclusively(() -> {
            working.countDown();
            try {
                proceed.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }));
        assertThat(working.await(10, TimeUnit.SECONDS)).isTrue();

        assertThat(rebuilder.start()).isTrue();
        Thread.sleep(300);
        verify(words, never()).words();
        // 기다리는 재색인이 있으면 새 작업을 시작하지 않는다
        assertThat(rebuilder.runExclusively(() -> { })).isFalse();
        proceed.countDown();
        worker.join();

        await().atMost(Duration.ofSeconds(10)).until(() -> openSearch.current().isPresent());
    }

    @Test
    void 실패해도_잠금과_도는_중_표시가_풀린다() {
        DictionaryReader words = spy(dictionary);
        doThrow(new IllegalStateException("사전 실패")).doThrow(new IllegalStateException("사전 실패"))
                .doCallRealMethod().when(words).words();
        IndexRebuilder rebuilder = rebuilder(documents, words, openSearch);

        // 부른 스레드에서 실패
        assertThatThrownBy(rebuilder::rebuild).hasMessage("사전 실패");
        assertThat(rebuilder.runExclusively(() -> { })).isTrue();
        // 뒤에서 실패
        assertThat(rebuilder.start()).isTrue();
        await().atMost(Duration.ofSeconds(10)).until(() -> rebuilder.runExclusively(() -> { }));
        // runExclusively의 작업이 실패
        assertThatThrownBy(() -> rebuilder.runExclusively(() -> {
            throw new IllegalStateException("작업 실패");
        })).hasMessage("작업 실패");

        assertThat(rebuilder.start()).isTrue();
        await().atMost(Duration.ofSeconds(10)).until(() -> openSearch.current().isPresent());
    }

    private IndexRebuilder rebuilder(ProductDocumentReader reader, OpenSearchClient client) {
        return rebuilder(reader, dictionary, client);
    }

    private IndexRebuilder rebuilder(ProductDocumentReader reader, DictionaryReader words, OpenSearchClient client) {
        SearchProperties batchOfTwo = new SearchProperties(url, Duration.ofSeconds(1), Duration.ofSeconds(1),
                Duration.ofSeconds(30), false, Duration.ofSeconds(1), 500, 2, Duration.ofSeconds(30));
        IndexRebuilder rebuilder = new IndexRebuilder(client, reader, words, jdbc, batchOfTwo, clock);
        created.add(rebuilder);
        return rebuilder;
    }

    private void products(int count) {
        long brand = brand("노던");
        for (int i = 1; i <= count; i++) {
            product(brand, "TOP", "SHIRT", "셔츠" + i, 50000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        }
    }

    private static ProductDocument document(long id, String status) {
        return new ProductDocument(id, "셔츠 노던", "셔츠", status, "TOP", "SHIRT", 1, 0, 1000, 0, 0, 0, 0, 0);
    }

    private List<String> dictionaryOfCurrentIndex() {
        List<String> words = new ArrayList<>();
        get("/products/_settings").iterator().next()
                .at("/settings/index/analysis/tokenizer/nori_dict_tokenizer/user_dictionary_rules")
                .forEach(word -> words.add(word.asString()));
        return words;
    }

    private List<String> indexNames() {
        return List.copyOf(get("/products-*/_alias").propertyNames());
    }

    private JsonNode get(String path) {
        return new JsonMapper().readTree(RestClient.create(url).get().uri(path).retrieve().body(byte[].class));
    }
}
