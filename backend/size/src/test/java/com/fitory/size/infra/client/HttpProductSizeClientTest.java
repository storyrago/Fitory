package com.fitory.size.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.size.application.product.ProductNotFoundException;
import com.fitory.size.application.product.ProductSizeInfo;
import com.fitory.size.application.product.ProductUnavailableException;
import com.fitory.size.application.product.SizeOption;
import com.fitory.size.application.product.VariantSizeInfo;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import com.fitory.size.support.FakeHttpServer;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpProductSizeClientTest {

    private static final String VARIANT = """
            {"productId": 12, "variantId": 45, "brandName": "브랜드A", "productName": "반팔티",
             "category": "TOP", "subType": "SHORT_SLEEVE_TEE", "fit": "REGULAR",
             "shoulderType": "NORMAL", "silhouette": null, "sizeLabel": "L",
             "measurements": [{"item": "CHEST", "valueCm": 55.0}, {"item": "TOTAL_LENGTH", "valueCm": 72.0}]}""";

    private static final String PRODUCT = """
            {"productId": 20, "brandName": "브랜드B", "productName": "데님",
             "category": "BOTTOM", "subType": "DENIM", "fit": "SEMI_OVER",
             "shoulderType": null, "silhouette": "TAPERED",
             "sizes": [
               {"variantId": 51, "sizeLabel": "30", "measurements": [{"item": "WAIST", "valueCm": 39.0}]},
               {"variantId": 52, "sizeLabel": "32",
                "measurements": [{"item": "WAIST", "valueCm": 41.5}, {"item": "THIGH", "valueCm": 33.0}]}
             ]}""";

    private final FakeHttpServer product = new FakeHttpServer();

    @AfterEach
    void tearDown() {
        product.close();
    }

    private HttpProductSizeClient clientAt(String baseUrl) {
        return new HttpProductSizeClient(FakeHttpServer.internalClient(baseUrl));
    }

    @Test
    void 옵션의_사이즈_정보를_읽는다() {
        product.respond(200, VARIANT);

        VariantSizeInfo info = clientAt(product.baseUrl()).variant(45);

        assertThat(product.requests().getFirst().getPath()).isEqualTo("/internal/variants/45/size-info");
        assertThat(info.productId()).isEqualTo(12);
        assertThat(info.variantId()).isEqualTo(45);
        assertThat(info.brandName()).isEqualTo("브랜드A");
        assertThat(info.productName()).isEqualTo("반팔티");
        assertThat(info.category()).isEqualTo(Category.TOP);
        assertThat(info.subType()).isEqualTo(SubType.SHORT_SLEEVE_TEE);
        assertThat(info.fit()).isEqualTo(Fit.REGULAR);
        assertThat(info.shoulderType()).isEqualTo(ShoulderType.NORMAL);
        assertThat(info.silhouette()).isNull();
        assertThat(info.sizeLabel()).isEqualTo("L");
        assertThat(info.measurements()).containsOnlyKeys(MeasurementItem.CHEST, MeasurementItem.TOTAL_LENGTH);
        assertThat(info.measurements().get(MeasurementItem.CHEST)).isEqualByComparingTo("55.0");
        assertThat(info.measurements().get(MeasurementItem.TOTAL_LENGTH)).isEqualByComparingTo("72.0");
    }

    @Test
    void 상품의_사이즈를_받은_순서대로_읽는다() {
        product.respond(200, PRODUCT);

        ProductSizeInfo info = clientAt(product.baseUrl()).product(20);

        assertThat(product.requests().getFirst().getPath()).isEqualTo("/internal/products/20/size-info");
        assertThat(info.productId()).isEqualTo(20);
        assertThat(info.category()).isEqualTo(Category.BOTTOM);
        assertThat(info.subType()).isEqualTo(SubType.DENIM);
        assertThat(info.fit()).isEqualTo(Fit.SEMI_OVER);
        assertThat(info.shoulderType()).isNull();
        assertThat(info.silhouette()).isEqualTo(Silhouette.TAPERED);
        assertThat(info.sizes()).extracting(SizeOption::sizeLabel).containsExactly("30", "32");
        assertThat(info.sizes()).extracting(SizeOption::variantId).containsExactly(51L, 52L);
        assertThat(info.sizes().get(1).measurements()).containsOnlyKeys(MeasurementItem.WAIST, MeasurementItem.THIGH);
        assertThat(info.sizes().get(1).measurements().get(MeasurementItem.WAIST)).isEqualByComparingTo("41.5");
    }

    @Test
    void 없으면_ProductNotFoundException이다() {
        product.respond(404, "{}");

        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45)).isInstanceOf(ProductNotFoundException.class);
        assertThatThrownBy(() -> clientAt(product.baseUrl()).product(20)).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void product가_오류를_주거나_늦거나_없으면_ProductUnavailableException이다() {
        product.respond(500, "{}");
        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class);

        product.respond(200, VARIANT).delay(Duration.ofSeconds(3));
        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class);

        assertThatThrownBy(() -> clientAt(FakeHttpServer.closedBaseUrl()).product(20))
                .isInstanceOf(ProductUnavailableException.class);
    }

    @Test
    void 모르는_값이_오면_ProductUnavailableException이다() {
        product.respond(200, VARIANT.replace("\"TOP\"", "\"HAT\""));

        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class);
    }

    @Test
    void 측정값의_item이_null이면_ProductUnavailableException이다() {
        product.respond(200, VARIANT.replace("\"item\": \"CHEST\"", "\"item\": null"));

        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class)
                .hasMessageContaining("item");
    }

    @Test
    void 측정값의_valueCm이_null이면_ProductUnavailableException이다() {
        product.respond(200, VARIANT.replace("\"valueCm\": 55.0", "\"valueCm\": null"));

        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class)
                .hasMessageContaining("valueCm");
    }

    @Test
    void category가_없으면_ProductUnavailableException이다() {
        product.respond(200, VARIANT.replace("\"category\": \"TOP\",", ""));

        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class)
                .hasMessageContaining("category");
    }

    @Test
    void sizeLabel이_없으면_ProductUnavailableException이다() {
        product.respond(200, VARIANT.replace("\"sizeLabel\": \"L\",", ""));

        assertThatThrownBy(() -> clientAt(product.baseUrl()).variant(45))
                .isInstanceOf(ProductUnavailableException.class)
                .hasMessageContaining("sizeLabel");
    }

    @Test
    void 상품의_sizes가_비었거나_없으면_ProductUnavailableException이다() {
        product.respond(200, PRODUCT.replaceAll("(?s)\"sizes\": \\[.*\\]", "\"sizes\": []"));
        assertThatThrownBy(() -> clientAt(product.baseUrl()).product(20))
                .isInstanceOf(ProductUnavailableException.class)
                .hasMessageContaining("sizes");

        product.respond(200, PRODUCT.replaceAll("(?s)\"sizes\": \\[.*\\]", "\"sizes\": null"));
        assertThatThrownBy(() -> clientAt(product.baseUrl()).product(20))
                .isInstanceOf(ProductUnavailableException.class)
                .hasMessageContaining("sizes");
    }
}
