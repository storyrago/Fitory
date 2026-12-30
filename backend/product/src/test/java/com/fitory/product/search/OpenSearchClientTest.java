package com.fitory.product.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.product.support.OpenSearchIntegrationTest;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class OpenSearchClientTest extends OpenSearchIntegrationTest {

    private static final Map<String, Object> MATCH_ALL = Map.of("query", Map.of("match_all", Map.of()));

    @Test
    void 만든_인덱스에_문서를_넣고_별칭으로_읽는다() {
        create("products-1");
        assertThat(openSearch.bulk("products-1", List.of(doc(1, "린넨셔츠 노던")), List.of()).rejected()).isEmpty();
        openSearch.refresh("products-1");
        openSearch.pointAlias("products-1");

        assertThat(openSearch.count("products")).isEqualTo(1);
        assertThat(openSearch.current()).contains(new IndexInfo("products-1", IndexDefinition.SCHEMA_VERSION));
    }

    @Test
    void 문서의_값이_모두_제자리에_들어간다() {
        create("products-1");
        openSearch.bulk("products-1", List.of(new ProductDocument(7, "린넨셔츠 노던", "셔츠 남방", "ON_SALE", "TOP",
                "SHIRT", 3, 1_700_000_000_000L, 9000, 10, 4, 5, 13, 3)), List.of());
        openSearch.refresh("products-1");
        openSearch.pointAlias("products-1");

        JsonNode hit = openSearch.search(MATCH_ALL).at("/hits/hits/0");
        assertThat(hit.path("_id").asString()).isEqualTo("7");
        JsonNode source = hit.path("_source");
        assertThat(source.path("product_id").asLong()).isEqualTo(7);
        assertThat(source.path("name_brand").asString()).isEqualTo("린넨셔츠 노던");
        assertThat(source.path("words").asString()).isEqualTo("셔츠 남방");
        assertThat(source.path("status").asString()).isEqualTo("ON_SALE");
        assertThat(source.path("category").asString()).isEqualTo("TOP");
        assertThat(source.path("sub_type").asString()).isEqualTo("SHIRT");
        assertThat(source.path("brand_id").asLong()).isEqualTo(3);
        assertThat(source.path("created_at").asLong()).isEqualTo(1_700_000_000_000L);
        assertThat(source.path("sale_price").asInt()).isEqualTo(9000);
        assertThat(source.path("discount_rate").asInt()).isEqualTo(10);
        assertThat(source.path("wish_count").asInt()).isEqualTo(4);
        assertThat(source.path("sales_30d").asInt()).isEqualTo(5);
        assertThat(source.path("rating_sum").asInt()).isEqualTo(13);
        assertThat(source.path("review_count").asInt()).isEqualTo(3);
    }

    @Test
    void 사전에_있는_단어는_붙여_써도_띄어_써도_찾는다() {
        create("products-1");
        openSearch.bulk("products-1", List.of(doc(1, "린넨셔츠 노던"), doc(2, "린넨 셔츠 노던"), doc(3, "니트 노던")),
                List.of());
        openSearch.refresh("products-1");
        openSearch.pointAlias("products-1");

        for (String keyword : List.of("린넨셔츠", "린넨 셔츠")) {
            JsonNode found = openSearch.search(Map.of("query",
                    Map.of("match", Map.of("name_brand", Map.of("query", keyword, "operator", "and")))));
            assertThat(found.at("/hits/total/value").asInt()).as(keyword).isEqualTo(2);
        }
    }

    @Test
    void 별칭을_옮기면_옛_인덱스는_지워진다() {
        create("products-1");
        openSearch.pointAlias("products-1");
        create("products-2");

        openSearch.pointAlias("products-2");

        assertThat(openSearch.current()).map(IndexInfo::name).contains("products-2");
        assertThatThrownBy(() -> openSearch.count("products-1")).isInstanceOf(IndexMissingException.class);
    }

    @Test
    void 별칭으로_넣고_지운다() {
        create("products-1");
        openSearch.pointAlias("products-1");
        openSearch.bulk("products", List.of(doc(1, "린넨셔츠"), doc(2, "니트")), List.of());

        assertThat(openSearch.bulk("products", List.of(), List.of(1L)).rejected()).isEmpty();

        openSearch.refresh("products");
        assertThat(openSearch.count("products")).isEqualTo(1);
    }

    @Test
    void 없는_문서를_지워도_거부로_치지_않는다() {
        create("products-1");

        assertThat(openSearch.bulk("products-1", List.of(), List.of(999L)).rejected()).isEmpty();
    }

    @Test
    void 거부된_문서만_알려_주고_나머지는_넣는다() {
        create("products-1");
        // keyword 하나의 값은 32,766바이트를 넘을 수 없다
        ProductDocument tooLong = new ProductDocument(1, "린넨셔츠", "셔츠 남방", "A".repeat(32_767), "TOP", "SHIRT",
                1, 0, 1000, 0, 0, 0, 0, 0);

        BulkResult result = openSearch.bulk("products-1", List.of(tooLong, doc(2, "니트")), List.of());

        assertThat(result.rejected()).containsOnlyKeys(1L);
        assertThat(result.rejected().get(1L)).contains("status");
        openSearch.refresh("products-1");
        assertThat(openSearch.count("products-1")).isEqualTo(1);
    }

    @Test
    void 인덱스가_없으면_IndexMissingException이고_만들지_않는다() {
        assertThatThrownBy(() -> openSearch.bulk("products", List.of(doc(1, "린넨셔츠")), List.of()))
                .isInstanceOf(IndexMissingException.class);
        assertThatThrownBy(() -> openSearch.bulk("products", List.of(), List.of(1L)))
                .isInstanceOf(IndexMissingException.class);
        assertThatThrownBy(() -> openSearch.search(MATCH_ALL)).isInstanceOf(IndexMissingException.class);

        assertThat(openSearch.current()).isEmpty();
        assertThatThrownBy(() -> openSearch.count("products")).isInstanceOf(IndexMissingException.class);
    }

    @Test
    void 닿지_않으면_SearchUnavailableException이다() {
        OpenSearchClient unreachable = clientOf("http://localhost:1");

        assertThatThrownBy(() -> unreachable.search(MATCH_ALL)).isExactlyInstanceOf(SearchUnavailableException.class);
        assertThatThrownBy(unreachable::current).isExactlyInstanceOf(SearchUnavailableException.class);
        assertThatThrownBy(() -> unreachable.bulk("products", List.of(doc(1, "린넨셔츠")), List.of()))
                .isExactlyInstanceOf(SearchUnavailableException.class);
    }

    @Test
    void 연결만_받고_답하지_않으면_제한_시간_뒤_SearchUnavailableException이다() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            OpenSearchClient client = clientOf("http://127.0.0.1:" + silent.getLocalPort());

            long start = System.nanoTime();
            assertThatThrownBy(() -> client.search(MATCH_ALL)).isExactlyInstanceOf(SearchUnavailableException.class);
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(5));
        }
    }

    private void create(String index) {
        openSearch.createIndex(index, IndexDefinition.body(List.of("린넨", "셔츠")));
    }

    private static OpenSearchClient clientOf(String url) {
        return new OpenSearchClient(new SearchProperties(url, Duration.ofSeconds(1), Duration.ofSeconds(1),
                Duration.ofSeconds(30), false, Duration.ofSeconds(1), 500, 1000, Duration.ofSeconds(30)));
    }

    private static ProductDocument doc(long id, String nameBrand) {
        return new ProductDocument(id, nameBrand, "셔츠 남방", "ON_SALE", "TOP", "SHIRT", 1, 0, 1000, 0, 0, 0, 0, 0);
    }
}
