package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class InternalSizeInfoApiTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";

    private long tee;
    private long teeS;
    private long teeM;
    private long teeL;

    @BeforeEach
    void setUp() {
        long b = brand("노던 웍스");
        tee = product(b, "TOP", "SHORT_SLEEVE_TEE", "OVER", "DROP", null, "헤비 오버 반팔티", 39000, 0, "ON_SALE", AT);
        // 사이즈 순서와 넣는 순서를 일부러 다르게 한다
        teeL = variant(tee, "L", 3, 10, Map.of("TOTAL_LENGTH", 74.0, "SHOULDER", 56.0, "CHEST", 60.0, "SLEEVE", 24.0));
        teeS = variant(tee, "S", 1, 10, Map.of("TOTAL_LENGTH", 70.0, "SHOULDER", 53.0, "CHEST", 55.0, "SLEEVE", 22.0));
        // 품절이어도 사이즈 정보는 돌려준다
        teeM = variant(tee, "M", 2, 0, Map.of("TOTAL_LENGTH", 72.0, "SHOULDER", 54.5, "CHEST", 57.5, "SLEEVE", 23.0));
    }

    private static List<String> keys(JsonNode node) {
        return node.properties().stream().map(Map.Entry::getKey).toList();
    }

    private static List<String> items(JsonNode measurements) {
        List<String> items = new ArrayList<>();
        for (JsonNode m : measurements) {
            items.add(m.get("item").asString());
        }
        return items;
    }

    private static double value(JsonNode measurements, String item) {
        for (JsonNode m : measurements) {
            if (m.get("item").asString().equals(item)) {
                return m.get("valueCm").asDouble();
            }
        }
        throw new AssertionError(item + " 항목이 없습니다");
    }

    @Test
    void 사이즈_옵션_하나의_상품_정보와_실측을_돌려준다() {
        Res r = client.get("/internal/variants/" + teeM + "/size-info");

        assertThat(r.status()).isEqualTo(200);
        JsonNode body = r.body();
        assertThat(keys(body)).containsExactlyInAnyOrder("productId", "variantId", "brandName", "productName",
                "category", "subType", "fit", "shoulderType", "silhouette", "sizeLabel", "measurements");
        assertThat(body.get("productId").asLong()).isEqualTo(tee);
        assertThat(body.get("variantId").asLong()).isEqualTo(teeM);
        assertThat(body.get("brandName").asString()).isEqualTo("노던 웍스");
        assertThat(body.get("productName").asString()).isEqualTo("헤비 오버 반팔티");
        assertThat(body.get("category").asString()).isEqualTo("TOP");
        assertThat(body.get("subType").asString()).isEqualTo("SHORT_SLEEVE_TEE");
        assertThat(body.get("fit").asString()).isEqualTo("OVER");
        assertThat(body.get("shoulderType").asString()).isEqualTo("DROP");
        assertThat(body.get("silhouette").isNull()).isTrue();
        assertThat(body.get("sizeLabel").asString()).isEqualTo("M");
        assertThat(items(body.get("measurements"))).containsExactly("TOTAL_LENGTH", "SHOULDER", "CHEST", "SLEEVE");
        assertThat(keys(body.get("measurements").get(0))).containsExactlyInAnyOrder("item", "valueCm");
        assertThat(value(body.get("measurements"), "CHEST")).isEqualTo(57.5);
        assertThat(value(body.get("measurements"), "SHOULDER")).isEqualTo(54.5);
    }

    @Test
    void 바지는_어깨_구조가_null이고_실루엣이_있다() {
        long denim = product(brand("데님 랩"), "BOTTOM", "DENIM", "SEMI_OVER", null, "TAPERED", "테이퍼드 데님",
                69000, 0, "ON_SALE", AT);
        long v = variant(denim, "30", 1, 10, Map.of("THIGH", 32.0, "WAIST", 40.0, "HEM", 18.5));

        JsonNode body = client.get("/internal/variants/" + v + "/size-info").body();

        assertThat(body.get("category").asString()).isEqualTo("BOTTOM");
        assertThat(body.get("fit").asString()).isEqualTo("SEMI_OVER");
        assertThat(body.get("shoulderType").isNull()).isTrue();
        assertThat(body.get("silhouette").asString()).isEqualTo("TAPERED");
        assertThat(body.get("sizeLabel").asString()).isEqualTo("30");
        assertThat(items(body.get("measurements"))).containsExactly("WAIST", "THIGH", "HEM");
        assertThat(value(body.get("measurements"), "HEM")).isEqualTo(18.5);
    }

    @Test
    void 상품의_모든_사이즈를_작은_것부터_돌려준다() {
        Res r = client.get("/internal/products/" + tee + "/size-info");

        assertThat(r.status()).isEqualTo(200);
        JsonNode body = r.body();
        assertThat(keys(body)).containsExactlyInAnyOrder("productId", "brandName", "productName",
                "category", "subType", "fit", "shoulderType", "silhouette", "sizes");
        assertThat(body.get("productId").asLong()).isEqualTo(tee);
        assertThat(body.get("brandName").asString()).isEqualTo("노던 웍스");
        assertThat(body.get("productName").asString()).isEqualTo("헤비 오버 반팔티");
        assertThat(body.get("category").asString()).isEqualTo("TOP");
        assertThat(body.get("subType").asString()).isEqualTo("SHORT_SLEEVE_TEE");
        assertThat(body.get("fit").asString()).isEqualTo("OVER");
        assertThat(body.get("shoulderType").asString()).isEqualTo("DROP");
        assertThat(body.get("silhouette").isNull()).isTrue();

        JsonNode sizes = body.get("sizes");
        assertThat(sizes.size()).isEqualTo(3);
        assertThat(keys(sizes.get(0))).containsExactlyInAnyOrder("variantId", "sizeLabel", "measurements");
        assertThat(sizes.get(0).get("variantId").asLong()).isEqualTo(teeS);
        assertThat(sizes.get(0).get("sizeLabel").asString()).isEqualTo("S");
        assertThat(sizes.get(1).get("variantId").asLong()).isEqualTo(teeM);
        assertThat(sizes.get(1).get("sizeLabel").asString()).isEqualTo("M");
        assertThat(sizes.get(2).get("variantId").asLong()).isEqualTo(teeL);
        assertThat(sizes.get(2).get("sizeLabel").asString()).isEqualTo("L");
        assertThat(items(sizes.get(2).get("measurements"))).containsExactly("TOTAL_LENGTH", "SHOULDER", "CHEST", "SLEEVE");
        assertThat(value(sizes.get(0).get("measurements"), "CHEST")).isEqualTo(55.0);
        assertThat(value(sizes.get(2).get("measurements"), "CHEST")).isEqualTo(60.0);
    }

    @Test
    void FREE_상품은_사이즈가_하나다() {
        long free = product(brand("브랜드"), "TOP", "KNIT", "OVER", "NORMAL", null, "프리 니트", 59000, 0, "ON_SALE", AT);
        long v = variant(free, "FREE", 1, 10, Map.of("TOTAL_LENGTH", 68.0, "SHOULDER", 55.0, "CHEST", 62.0, "SLEEVE", 58.0));

        JsonNode sizes = client.get("/internal/products/" + free + "/size-info").body().get("sizes");

        assertThat(sizes.size()).isEqualTo(1);
        assertThat(sizes.get(0).get("variantId").asLong()).isEqualTo(v);
        assertThat(sizes.get(0).get("sizeLabel").asString()).isEqualTo("FREE");
    }

    @Test
    void 판매_중지_상품도_돌려준다() {
        long stopped = product(brand("브랜드"), "TOP", "SHIRT", "단종 셔츠", 30000, 0, "STOPPED", AT);
        long v = variant(stopped, "M", 1, 10, Map.of("CHEST", 56.0));

        assertThat(client.get("/internal/variants/" + v + "/size-info").status()).isEqualTo(200);
        assertThat(client.get("/internal/products/" + stopped + "/size-info").status()).isEqualTo(200);
    }

    @Test
    void 없는_번호는_404다() {
        for (String path : List.of("/internal/variants/999999/size-info", "/internal/products/999999/size-info",
                "/internal/variants/abc/size-info", "/internal/products/abc/size-info")) {
            Res r = client.get(path);
            assertThat(r.status()).as(path).isEqualTo(404);
            assertThat(r.body().get("code").asString()).as(path).isEqualTo("NOT_FOUND");
        }
    }
}
