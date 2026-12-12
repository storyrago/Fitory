package com.fitory.review.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.review.application.product.ProductNotFoundException;
import com.fitory.review.application.product.ProductUnavailableException;
import com.fitory.review.application.product.VariantInfo;
import com.fitory.review.support.FakeHttpServer;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpProductClientTest {

    // size가 쓰는 응답 그대로다. review는 네 값만 읽고 나머지는 무시한다
    private static final String VARIANT = """
            {"productId": 12, "variantId": 45, "brandName": "브랜드A", "productName": "반팔티",
             "category": "TOP", "subType": "SHORT_SLEEVE_TEE", "fit": "REGULAR",
             "shoulderType": "NORMAL", "silhouette": null, "sizeLabel": "L",
             "measurements": [{"item": "CHEST", "valueCm": 55.0}]}""";

    private final FakeHttpServer product = new FakeHttpServer();

    @AfterEach
    void tearDown() {
        product.close();
    }

    private HttpProductClient clientAt(String baseUrl) {
        return new HttpProductClient(FakeHttpServer.internalClient(baseUrl));
    }

    @Test
    void variant의_상품_정보를_읽는다() {
        product.respond(200, VARIANT);

        VariantInfo info = clientAt(product.baseUrl()).variant(45);

        assertThat(product.requests().getFirst().getPath()).isEqualTo("/internal/variants/45/size-info");
        assertThat(info).isEqualTo(new VariantInfo(12, "브랜드A", "반팔티", "L"));
    }

    @Test
    void 없는_variant는_ProductNotFoundException이다() {
        product.respond(404, "{\"code\":\"NOT_FOUND\"}");

        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45)).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void 서버_오류와_연결_실패와_시간_초과는_ProductUnavailableException이다() {
        product.respond(500, "{}");
        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class);

        assertThatThrownBy(() -> clientAt(FakeHttpServer.closedBaseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class);

        product.respond(200, VARIANT).delay(Duration.ofSeconds(3));
        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class);
    }

    @Test
    void 필요한_값이_빠진_응답은_ProductUnavailableException이다() {
        product.respond(200, "{\"productId\": 12, \"brandName\": \"브랜드A\", \"productName\": \"반팔티\"}");

        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class);
    }
}
