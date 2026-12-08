package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class ProductDetailApiTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";

    private List<String> codes(JsonNode items) {
        List<String> codes = new ArrayList<>();
        for (JsonNode item : items) {
            codes.add(item.get("code").asString());
        }
        return codes;
    }

    @Test
    void 상품_정보와_브랜드와_이미지를_돌려준다() {
        long b = brand("노던 웍스");
        long p = product(b, "TOP", "SHIRT", "옥스포드 셔츠", 39900, 15, "ON_SALE", AT);
        image(p, "DETAIL", "/images/products/1/detail.svg", 3);
        image(p, "MAIN", "/images/products/1/main.svg", 1);

        Res r = client.get("/api/products/" + p);

        assertThat(r.status()).isEqualTo(200);
        JsonNode body = r.body();
        assertThat(body.get("id").asLong()).isEqualTo(p);
        assertThat(body.get("name").asString()).isEqualTo("옥스포드 셔츠");
        assertThat(body.get("description").asString()).isEqualTo("상세 설명");
        assertThat(body.get("category").asString()).isEqualTo("TOP");
        assertThat(body.get("categoryName").asString()).isEqualTo("상의");
        assertThat(body.get("subTypeName").asString()).isEqualTo("셔츠");
        assertThat(body.get("fit").asString()).isEqualTo("REGULAR");
        assertThat(body.get("fitName").asString()).isEqualTo("레귤러");
        assertThat(body.get("listPrice").asInt()).isEqualTo(39900);
        assertThat(body.get("discountRate").asInt()).isEqualTo(15);
        assertThat(body.get("salePrice").asInt()).isEqualTo(33915);
        assertThat(body.get("status").asString()).isEqualTo("ON_SALE");
        assertThat(body.get("brand").get("id").asLong()).isEqualTo(b);
        assertThat(body.get("brand").get("name").asString()).isEqualTo("노던 웍스");
        assertThat(body.get("images").get(0).get("type").asString()).isEqualTo("MAIN");
        assertThat(body.get("images").get(1).get("path").asString()).isEqualTo("/images/products/1/detail.svg");
    }

    @Test
    void 사이즈표는_세부_유형의_항목_순서와_사이즈_순서를_따른다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 0, "ON_SALE", AT);
        variant(p, "L", 2, 10, Map.of("TOTAL_LENGTH", 72.0, "SHOULDER", 53.5, "CHEST", 58.5, "SLEEVE", 62.0));
        long m = variant(p, "M", 1, 10, Map.of("TOTAL_LENGTH", 70.0, "SHOULDER", 52.0, "CHEST", 56.0, "SLEEVE", 61.0));

        JsonNode chart = client.get("/api/products/" + p).body().get("sizeChart");

        assertThat(codes(chart.get("items"))).containsExactly("TOTAL_LENGTH", "SHOULDER", "CHEST", "SLEEVE");
        assertThat(chart.get("items").get(0).get("name").asString()).isEqualTo("총장");
        assertThat(chart.get("sizes").size()).isEqualTo(2);
        JsonNode first = chart.get("sizes").get(0);
        assertThat(first.get("variantId").asLong()).isEqualTo(m);
        assertThat(first.get("label").asString()).isEqualTo("M");
        assertThat(first.get("values").get("TOTAL_LENGTH").asDouble()).isEqualTo(70.0);
        assertThat(first.get("values").get("SHOULDER").asDouble()).isEqualTo(52.0);
        assertThat(chart.get("sizes").get(1).get("values").get("CHEST").asDouble()).isEqualTo(58.5);
    }

    @Test
    void 베스트의_사이즈표에는_소매길이가_없다() {
        long p = product(brand("브랜드"), "OUTER", "VEST", "베스트", 59000, 0, "ON_SALE", AT);
        variant(p, "M", 1, 10, Map.of("TOTAL_LENGTH", 65.0, "SHOULDER", 42.0, "CHEST", 55.0));
        JsonNode chart = client.get("/api/products/" + p).body().get("sizeChart");
        assertThat(codes(chart.get("items"))).containsExactly("TOTAL_LENGTH", "SHOULDER", "CHEST");
        assertThat(chart.get("sizes").get(0).get("values").has("SLEEVE")).isFalse();
    }

    @Test
    void 하의의_핏_이름과_실측_항목은_하의_기준이다() {
        long p = product(brand("브랜드"), "BOTTOM", "DENIM", "데님", 69000, 0, "ON_SALE", AT);
        JsonNode body = client.get("/api/products/" + p).body();
        assertThat(body.get("fitName").asString()).isEqualTo("레귤러 · 스트레이트");
        assertThat(codes(body.get("sizeChart").get("items")))
                .containsExactly("TOTAL_LENGTH", "WAIST", "HIP", "THIGH", "RISE", "HEM");
    }

    @Test
    void 바지는_실루엣과_함께_핏_이름을_보여_준다() {
        long p = product(brand("브랜드"), "BOTTOM", "SLACKS", "SEMI_OVER", null, "TAPERED", "슬랙스",
                59000, 0, "ON_SALE", AT);
        JsonNode body = client.get("/api/products/" + p).body();
        assertThat(body.get("fit").asString()).isEqualTo("SEMI_OVER");
        assertThat(body.get("silhouette").asString()).isEqualTo("TAPERED");
        assertThat(body.get("fitName").asString()).isEqualTo("세미와이드 · 테이퍼드");
    }

    @Test
    void 상의는_실루엣이_null이고_어깨_구조는_공개하지_않는다() {
        long p = product(brand("브랜드"), "TOP", "HOODIE", "OVER", "DROP", null, "후드", 59000, 0, "ON_SALE", AT);
        JsonNode body = client.get("/api/products/" + p).body();
        assertThat(body.get("fitName").asString()).isEqualTo("오버");
        assertThat(body.has("silhouette")).isTrue();
        assertThat(body.get("silhouette").isNull()).isTrue();
        assertThat(body.has("shoulderType")).isFalse();
    }

    @Test
    void 사이즈별_재고_상태를_알려_주고_6개_이상이면_수량을_숨긴다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 0, "ON_SALE", AT);
        variant(p, "S", 1, 0, Map.of());
        variant(p, "M", 2, 3, Map.of());
        variant(p, "L", 3, 10, Map.of());

        JsonNode stocks = client.get("/api/products/" + p).body().get("stocks");

        assertThat(stocks.get(0).get("label").asString()).isEqualTo("S");
        assertThat(stocks.get(0).get("status").asString()).isEqualTo("SOLD_OUT");
        assertThat(stocks.get(0).get("remaining").isNull()).isTrue();
        assertThat(stocks.get(1).get("status").asString()).isEqualTo("LOW");
        assertThat(stocks.get(1).get("remaining").asInt()).isEqualTo(3);
        assertThat(stocks.get(2).get("status").asString()).isEqualTo("AVAILABLE");
        assertThat(stocks.get(2).get("remaining").isNull()).isTrue();
    }

    @Test
    void 판매_중지_상품도_200이고_상태가_STOPPED로_나온다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "내린 셔츠", 39900, 0, "STOPPED", AT);
        Res r = client.get("/api/products/" + p);
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("status").asString()).isEqualTo("STOPPED");
    }

    @Test
    void 없는_번호는_404다() {
        Res r = client.get("/api/products/999999");
        assertThat(r.status()).isEqualTo(404);
        assertThat(r.body().get("code").asString()).isEqualTo("NOT_FOUND");
        assertThat(client.get("/api/products/abc").status()).isEqualTo(404);
    }
}
