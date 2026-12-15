package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class ProductSearchApiTest extends IntegrationTest {

    private long northern;
    private long linenShirt;
    private long summerBlouse;
    private long cottonShirt;
    private long linenSlacks;

    private static String q(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static List<Long> ids(Res r) {
        List<Long> ids = new ArrayList<>();
        r.body().get("items").forEach(item -> ids.add(item.get("id").asLong()));
        return ids;
    }

    @BeforeEach
    void setUp() {
        northern = brand("노던 웍스");
        long other = brand("다른 브랜드");
        // 상품명에 두 단어가 모두 있다
        linenShirt = product(northern, "TOP", "SHIRT", "린넨 셔츠", 49000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        material(linenShirt, "LINEN", 100);
        // 상품명에는 없고 소재(린넨)와 세부 유형(셔츠)으로만 맞는다
        summerBlouse = product(other, "TOP", "SHIRT", "썸머 블라우스", 39000, 0, "ON_SALE", "2026-01-02T00:00:00Z");
        material(summerBlouse, "LINEN", 55);
        material(summerBlouse, "COTTON", 45);
        cottonShirt = product(northern, "TOP", "SHIRT", "코튼 셔츠", 29000, 0, "ON_SALE", "2026-01-03T00:00:00Z");
        material(cottonShirt, "COTTON", 100);
        linenSlacks = product(northern, "BOTTOM", "SLACKS", "린넨 슬랙스", 59000, 0, "ON_SALE", "2026-01-04T00:00:00Z");
        material(linenSlacks, "LINEN", 100);
        // 판매 정지 상품은 검색에도 나오지 않는다
        long stopped = product(northern, "TOP", "SHIRT", "린넨 셔츠 구형", 19000, 0, "STOPPED", "2026-01-05T00:00:00Z");
        material(stopped, "LINEN", 100);
    }

    @Test
    void 속성과_세부_유형을_섞은_검색은_모두_맞는_상품만_돌려주고_상품명에_있는_상품이_위다() {
        Res r = client.get("/api/products?q=" + q("린넨 셔츠"));

        assertThat(r.status()).isEqualTo(200);
        assertThat(ids(r)).containsExactly(linenShirt, summerBlouse);
        assertThat(r.body().get("totalCount").asLong()).isEqualTo(2);
    }

    @Test
    void 카테고리_없이_검색하면_모든_카테고리에서_찾고_카테고리를_주면_좁힌다() {
        assertThat(ids(client.get("/api/products?q=" + q("린넨"))))
                .containsExactlyInAnyOrder(linenShirt, summerBlouse, linenSlacks);
        assertThat(ids(client.get("/api/products?category=BOTTOM&q=" + q("린넨")))).containsExactly(linenSlacks);
    }

    @Test
    void 앞부분만_입력해도_찾는다() {
        assertThat(ids(client.get("/api/products?q=" + q("슬랙")))).containsExactly(linenSlacks);
    }

    @Test
    void 브랜드로_거르고_카테고리와_검색어를_함께_쓸_수_있다() {
        assertThat(ids(client.get("/api/products?brandId=" + northern)))
                .containsExactly(linenSlacks, cottonShirt, linenShirt);
        assertThat(ids(client.get("/api/products?brandId=" + northern + "&category=TOP")))
                .containsExactly(cottonShirt, linenShirt);
        assertThat(ids(client.get("/api/products?brandId=" + northern + "&q=" + q("린넨"))))
                .containsExactlyInAnyOrder(linenShirt, linenSlacks);
    }

    @Test
    void 검색_결과도_다른_정렬을_쓸_수_있다() {
        assertThat(ids(client.get("/api/products?sort=price_asc&q=" + q("린넨"))))
                .containsExactly(summerBlouse, linenShirt, linenSlacks);
    }

    @Test
    void 검색어가_공백뿐이면_일반_목록이다() {
        assertThat(ids(client.get("/api/products?category=TOP&q=" + q("   "))))
                .containsExactly(cottonShirt, summerBlouse, linenShirt);
    }

    private void assertInvalid(String path, String field, String message) {
        Res r = client.get(path);
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("INVALID_INPUT");
        JsonNode error = r.body().get("fieldErrors").get(0);
        assertThat(error.get("field").asString()).isEqualTo(field);
        assertThat(error.get("message").asString()).isEqualTo(message);
    }

    @Test
    void 잘못된_검색_조건은_400이다() {
        assertInvalid("/api/products?q=" + q("가".repeat(51)), "q", "검색어는 50자까지 입력할 수 있습니다.");
        assertInvalid("/api/products?q=" + q("a b c d e f"), "q", "검색어는 단어 5개까지 입력할 수 있습니다.");
        assertInvalid("/api/products?q=" + q("!!!"), "q", "검색어에 글자나 숫자가 있어야 합니다.");
        assertInvalid("/api/products?category=TOP&sort=relevance", "sort", "관련도순은 검색어가 있을 때만 쓸 수 있습니다.");
        assertInvalid("/api/products?brandId=abc", "brandId", "브랜드 번호는 숫자여야 합니다.");
        assertInvalid("/api/products?q=" + q("린넨") + "&subType=SHIRT", "subType", "카테고리에 없는 세부 유형입니다.");
    }
}
