package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;

class InternalVariantApiTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";
    private static final String BASE = "/internal/variants";

    private long productId;
    private long s;
    private long m;
    private long l;

    @BeforeEach
    void setUp() {
        long b = brand("노던 웍스");
        productId = product(b, "TOP", "SHIRT", "옥스포드 셔츠", 50000, 10, "ON_SALE", AT);
        image(productId, "MAIN", "/images/products/1/main-2.svg", 2);
        image(productId, "MAIN", "/images/products/1/main-1.svg", 1);
        s = variant(productId, "S", 1, 0, Map.of());
        m = variant(productId, "M", 2, 3, Map.of());
        l = variant(productId, "L", 3, 10, Map.of());
    }

    private static String ids(long... ids) {
        return LongStream.of(ids).mapToObj(String::valueOf).collect(Collectors.joining(","));
    }

    @Test
    void 사이즈_옵션별_상품_정보와_재고_상태를_돌려준다() {
        Res r = client.get(BASE + "?ids=" + ids(s, m, l));

        assertThat(r.status()).isEqualTo(200);
        JsonNode body = r.body();
        assertThat(body.size()).isEqualTo(3);
        for (JsonNode n : body) {
            assertThat(n.get("productId").asLong()).isEqualTo(productId);
            assertThat(n.get("brandName").asString()).isEqualTo("노던 웍스");
            assertThat(n.get("productName").asString()).isEqualTo("옥스포드 셔츠");
            assertThat(n.get("salePrice").asInt()).isEqualTo(45000);
            assertThat(n.get("productStatus").asString()).isEqualTo("ON_SALE");
            assertThat(n.get("mainImage").asString()).isEqualTo("/images/products/1/main-1.svg");
        }

        JsonNode small = body.get(0);
        assertThat(small.get("variantId").asLong()).isEqualTo(s);
        assertThat(small.get("sizeLabel").asString()).isEqualTo("S");
        assertThat(small.get("stockStatus").asString()).isEqualTo("SOLD_OUT");
        assertThat(small.get("remaining").isNull()).isTrue();

        JsonNode medium = body.get(1);
        assertThat(medium.get("variantId").asLong()).isEqualTo(m);
        assertThat(medium.get("sizeLabel").asString()).isEqualTo("M");
        assertThat(medium.get("stockStatus").asString()).isEqualTo("LOW");
        assertThat(medium.get("remaining").asInt()).isEqualTo(3);

        JsonNode large = body.get(2);
        assertThat(large.get("variantId").asLong()).isEqualTo(l);
        assertThat(large.get("sizeLabel").asString()).isEqualTo("L");
        assertThat(large.get("stockStatus").asString()).isEqualTo("AVAILABLE");
        assertThat(large.get("remaining").isNull()).isTrue();
    }

    @Test
    void 없는_번호는_빠지고_요청한_순서를_따른다() {
        Res r = client.get(BASE + "?ids=" + ids(l, 999999, s));

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().size()).isEqualTo(2);
        assertThat(r.body().get(0).get("variantId").asLong()).isEqualTo(l);
        assertThat(r.body().get(1).get("variantId").asLong()).isEqualTo(s);
    }

    @Test
    void 판매_중지_상품의_옵션은_STOPPED다() {
        long stopped = product(brand("브랜드"), "TOP", "SHIRT", "단종 셔츠", 30000, 0, "STOPPED", AT);
        long v = variant(stopped, "M", 1, 10, Map.of());

        Res r = client.get(BASE + "?ids=" + v);

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get(0).get("productStatus").asString()).isEqualTo("STOPPED");
        assertThat(r.body().get(0).get("mainImage").isNull()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?ids=", "51"})
    void 번호가_없거나_50개를_넘으면_400이다(String query) {
        String q = query.equals("51") ? "?ids=" + ids(LongStream.rangeClosed(1, 51).toArray()) : query;

        Res r = client.get(BASE + q);

        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("INVALID_INPUT");
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("ids");
    }

    @Test
    void 숫자가_아닌_번호가_있으면_400이다() {
        Res r = client.get(BASE + "?ids=1,abc");

        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("INVALID_INPUT");
    }
}
