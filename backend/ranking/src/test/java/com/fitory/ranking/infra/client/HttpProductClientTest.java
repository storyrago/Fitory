package com.fitory.ranking.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.ranking.application.product.ProductCard;
import com.fitory.ranking.application.product.ProductNotFoundException;
import com.fitory.ranking.application.product.ProductStatsRow;
import com.fitory.ranking.application.product.ProductUnavailableException;
import com.fitory.ranking.domain.Category;
import com.fitory.ranking.support.FakeHttpServer;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpProductClientTest {

    private static final String STATS = """
            [{"productId": 1, "category": "TOP", "subType": "HOODIE", "launchedAt": "2026-12-01", "sales30d": 5},
             {"productId": 2, "category": "TOP", "subType": "SANDAL", "launchedAt": "2026-12-01", "sales30d": 1},
             {"productId": 3, "category": "OUTER", "subType": "HOODIE", "launchedAt": "2026-12-01", "sales30d": 1}]""";

    private static final String CARDS = """
            [{"id": 7, "brandName": "브랜드A", "name": "후드", "mainImage": "/images/products/7/main.svg",
              "listPrice": 50000, "discountRate": 10, "salePrice": 45000, "soldOut": false}]""";

    private final FakeHttpServer product = new FakeHttpServer();

    @AfterEach
    void tearDown() {
        product.close();
    }

    private HttpProductClient clientAt(String baseUrl) {
        return new HttpProductClient(FakeHttpServer.internalClient(baseUrl));
    }

    @Test
    void 통계를_읽고_모르는_세부_유형과_카테고리가_어긋난_줄은_뺀다() {
        product.respond(200, STATS);

        List<ProductStatsRow> rows = clientAt(product.baseUrl()).stats();

        assertThat(product.requests().getFirst().getPath()).isEqualTo("/internal/products/stats");
        assertThat(rows).containsExactly(
                new ProductStatsRow(1, Category.TOP, "HOODIE", LocalDate.parse("2026-12-01"), 5));
    }

    @Test
    void 통계에_필요한_값이_빠지면_ProductUnavailableException이다() {
        product.respond(200, "[{\"productId\": 1, \"category\": \"TOP\", \"subType\": \"HOODIE\"}]");

        assertThatThrownBy(() -> clientAt(product.baseUrl()).stats()).isInstanceOf(ProductUnavailableException.class);
    }

    @Test
    void 서버_오류와_연결_실패와_시간_초과는_ProductUnavailableException이다() {
        product.respond(500, "{}");
        assertThatThrownBy(() -> clientAt(product.baseUrl()).stats()).isInstanceOf(ProductUnavailableException.class);

        assertThatThrownBy(() -> clientAt(FakeHttpServer.closedBaseUrl()).stats())
                .isInstanceOf(ProductUnavailableException.class);

        product.respond(200, STATS).delay(Duration.ofSeconds(3));
        assertThatThrownBy(() -> clientAt(product.baseUrl()).stats()).isInstanceOf(ProductUnavailableException.class);
    }

    @Test
    void 카드를_읽는다() {
        product.respond(200, CARDS);

        List<ProductCard> cards = clientAt(product.baseUrl()).cards(List.of(7L, 7L));

        assertThat(product.requests().getFirst().getPath()).isEqualTo("/internal/products/cards");
        assertThat(product.requests().getFirst().getQuery()).isEqualTo("ids=7");
        assertThat(cards).containsExactly(
                new ProductCard(7, "브랜드A", "후드", "/images/products/7/main.svg", 50000, 10, 45000, false));
    }

    @Test
    void 카드는_100개씩_나눠_부르고_번호가_없으면_부르지_않는다() {
        product.respond(200, "[]");
        HttpProductClient client = clientAt(product.baseUrl());

        assertThat(client.cards(List.of())).isEmpty();
        assertThat(product.requests()).isEmpty();

        client.cards(LongStream.rangeClosed(1, 150).boxed().toList());
        assertThat(product.requests()).hasSize(2);
        assertThat(product.requests().get(0).getQuery()).startsWith("ids=1,2,").endsWith(",100");
        assertThat(product.requests().get(1).getQuery()).startsWith("ids=101,").endsWith(",150");
    }

    @Test
    void 카드를_받지_못하면_ProductUnavailableException이다() {
        product.respond(503, "{}");

        assertThatThrownBy(() -> clientAt(product.baseUrl()).cards(List.of(1L)))
                .isInstanceOf(ProductUnavailableException.class);
    }

    @Test
    void variant의_상품_번호를_찾는다() {
        product.respond(200, """
                [{"variantId": 45, "productId": 12, "brandName": "A", "productName": "후드", "sizeLabel": "L"},
                 {"variantId": 46, "productId": 13, "brandName": "A", "productName": "코트", "sizeLabel": "M"}]""");

        Map<Long, Long> found = clientAt(product.baseUrl()).productIdsOf(List.of(45L, 46L));

        assertThat(product.requests().getFirst().getPath()).isEqualTo("/internal/variants");
        assertThat(product.requests().getFirst().getQuery()).isEqualTo("ids=45,46");
        assertThat(found).containsExactlyInAnyOrderEntriesOf(Map.of(45L, 12L, 46L, 13L));
    }

    @Test
    void product가_모르는_variant가_있으면_ProductNotFoundException이다() {
        product.respond(200, "[{\"variantId\": 45, \"productId\": 12}]");

        assertThatThrownBy(() -> clientAt(product.baseUrl()).productIdsOf(List.of(45L, 46L)))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void variant는_50개씩_나눠_부른다() {
        product.respond(200, "[]");

        assertThatThrownBy(() -> clientAt(product.baseUrl()).productIdsOf(LongStream.rangeClosed(1, 60).boxed().toList()))
                .isInstanceOf(ProductNotFoundException.class);
        assertThat(product.requests()).hasSize(2);
    }
}
