package com.fitory.order.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.order.application.ApiException;
import com.fitory.order.application.ErrorCode;
import com.fitory.order.application.VariantInfo;
import com.fitory.order.support.FakeHttpServer;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpProductCatalogTest {

    private static final String TWO_VARIANTS = """
            [
              {"variantId": 1, "productId": 10, "brandName": "브랜드A", "productName": "셔츠", "sizeLabel": "M",
               "mainImage": "/images/products/10/main.svg", "salePrice": 45000, "productStatus": "ON_SALE",
               "stockStatus": "LOW", "remaining": 3},
              {"variantId": 2, "productId": 20, "brandName": "브랜드B", "productName": "바지", "sizeLabel": "L",
               "mainImage": null, "salePrice": 9000, "productStatus": "STOPPED",
               "stockStatus": "AVAILABLE", "remaining": null}
            ]""";

    private final FakeHttpServer product = new FakeHttpServer();

    @AfterEach
    void tearDown() {
        product.close();
    }

    private HttpProductCatalog catalogAt(String baseUrl) {
        return new HttpProductCatalog(FakeHttpServer.internalClient(baseUrl));
    }

    private static void assertUnavailable(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.DEPENDENCY_UNAVAILABLE));
    }

    @Test
    void 옵션_번호로_묻고_번호별로_돌려준다() {
        product.respond(200, TWO_VARIANTS);

        Map<Long, VariantInfo> found = catalogAt(product.baseUrl()).findVariants(List.of(1L, 2L));

        assertThat(product.requests()).hasSize(1);
        assertThat(product.requests().getFirst().getPath()).isEqualTo("/internal/variants");
        assertThat(product.requests().getFirst().getQuery()).isEqualTo("ids=1,2");
        assertThat(found).containsOnlyKeys(1L, 2L);
        assertThat(found.get(1L)).isEqualTo(new VariantInfo(1, 10, "브랜드A", "셔츠", "M",
                "/images/products/10/main.svg", 45000, "ON_SALE", "LOW", 3));
        assertThat(found.get(2L)).isEqualTo(new VariantInfo(2, 20, "브랜드B", "바지", "L",
                null, 9000, "STOPPED", "AVAILABLE", null));
        assertThat(found.get(1L).onSale()).isTrue();
        assertThat(found.get(2L).onSale()).isFalse();
    }

    @Test
    void product가_오류를_주거나_늦거나_없으면_DEPENDENCY_UNAVAILABLE이다() {
        product.respond(500, "{}");
        assertUnavailable(() -> catalogAt(product.baseUrl()).findVariants(List.of(1L)));

        product.respond(200, TWO_VARIANTS).delay(Duration.ofSeconds(3));
        assertUnavailable(() -> catalogAt(product.baseUrl()).findVariants(List.of(1L)));

        assertUnavailable(() -> catalogAt(FakeHttpServer.closedBaseUrl()).findVariants(List.of(1L)));
    }

    @Test
    void 빈_목록이면_묻지_않고_빈_맵이다() {
        product.respond(200, TWO_VARIANTS);

        assertThat(catalogAt(product.baseUrl()).findVariants(List.of())).isEmpty();
        assertThat(product.requests()).isEmpty();
    }
}
