package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitory.product.search.IndexRebuilder;
import com.fitory.product.search.OpenSearchClient;
import com.fitory.product.support.OpenSearchIntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 검색어가 있는 목록은 OpenSearch가 번호와 순서를 정하고 PostgreSQL이 카드를 채운다. */
// SearchFallbackApiTest와 설정을 같게 두어 스프링 컨텍스트(와 컨테이너)를 함께 쓴다
@MockitoSpyBean(types = OpenSearchClient.class)
class OpenSearchProductSearchApiTest extends OpenSearchIntegrationTest {

    @Autowired
    IndexRebuilder rebuilder;

    @Test
    void 붙여_쓴_검색어로_찾고_카드의_값은_PostgreSQL에서_읽는다() {
        long brand = brand("노던");
        long spaced = shirt(brand, "린넨 셔츠", 1);
        long joined = shirt(brand, "린넨셔츠", 2);
        shirt(brand, "코튼 셔츠", 3);
        shirt(brand, "코튼 셔츠", 4);
        rebuilder.rebuild();
        // 색인은 그대로 두고 원본만 바꾼다
        jdbc.sql("UPDATE products SET list_price = 70000 WHERE id = ?").param(joined).update();

        Res r = search("린넨셔츠", "");

        assertThat(r.status()).isEqualTo(200);
        assertThat(ids(r)).containsExactly(joined, spaced);
        assertThat(r.body().get("items").get(0).get("salePrice").asInt()).isEqualTo(70000);
        assertThat(r.body().get("items").get(1).get("salePrice").asInt()).isEqualTo(50000);
        assertThat(r.body().get("totalCount").asLong()).isEqualTo(2);
        assertThat(r.body().get("totalPages").asInt()).isEqualTo(1);
        assertThat(r.body().get("page").asInt()).isEqualTo(1);
    }

    @Test
    void 카드는_OpenSearch가_정한_순서대로_나온다() {
        long brand = brand("노던");
        long first = product(brand, "TOP", "SHIRT", "린넨 셔츠", 30000, 0, "ON_SALE", day(1));
        long second = product(brand, "TOP", "SHIRT", "린넨 셔츠", 10000, 0, "ON_SALE", day(2));
        long third = product(brand, "TOP", "SHIRT", "린넨 셔츠", 20000, 0, "ON_SALE", day(3));
        rebuilder.rebuild();

        assertThat(ids(search("린넨", "&sort=price_asc"))).containsExactly(second, third, first);
        assertThat(ids(search("린넨", "&sort=price_desc"))).containsExactly(first, third, second);
    }

    @Test
    void 색인이_아직_옛_값이어도_판매를_멈춘_상품은_나오지_않는다() {
        long brand = brand("노던");
        long onSale = shirt(brand, "린넨 셔츠", 1);
        long stopped = shirt(brand, "린넨 셔츠", 2);
        long alsoOnSale = shirt(brand, "린넨 셔츠", 3);
        rebuilder.rebuild();
        jdbc.sql("UPDATE products SET status = 'STOPPED' WHERE id = ?").param(stopped).update();

        assertThat(ids(search("린넨 셔츠", ""))).containsExactly(alsoOnSale, onSale);
    }

    @Test
    void 로그인하면_찜한_상품에_wished가_true다() {
        long brand = brand("노던");
        long wished = shirt(brand, "린넨 셔츠", 1);
        long other = shirt(brand, "린넨 셔츠", 2);
        rebuilder.rebuild();
        assertThat(clientFor(3).put("/api/products/" + wished + "/wish").status()).isEqualTo(200);

        Res mine = clientFor(3).get(path("린넨", ""));
        assertThat(ids(mine)).containsExactly(other, wished);
        assertThat(mine.body().get("items").get(0).get("wished").asBoolean()).isFalse();
        assertThat(mine.body().get("items").get(1).get("wished").asBoolean()).isTrue();

        search("린넨", "").body().get("items").forEach(item -> assertThat(item.get("wished").asBoolean()).isFalse());
    }

    @Test
    void 검색어가_없으면_OpenSearch를_부르지_않는다() {
        long id = shirt(brand("노던"), "린넨 셔츠", 1);
        clearInvocations(openSearch);

        assertThat(ids(client.get("/api/products?category=TOP"))).containsExactly(id);
        assertThat(ids(client.get("/api/products?category=TOP&q=" + encode("  ")))).containsExactly(id);

        verify(openSearch, never()).search(any());
    }

    @Test
    void 검색_결과는_500페이지까지만_넘긴다() {
        long id = shirt(brand("노던"), "린넨 셔츠", 1);
        JsonNode many = new JsonMapper().readTree(
                "{\"hits\":{\"total\":{\"value\":20000},\"hits\":[{\"_id\":\"" + id + "\"}]}}");
        doReturn(many).when(openSearch).search(any());

        Res last = search("린넨", "&page=500");
        assertThat(ids(last)).containsExactly(id);
        assertThat(last.body().get("totalCount").asLong()).isEqualTo(20_000);
        assertThat(last.body().get("totalPages").asInt()).isEqualTo(500);

        clearInvocations(openSearch);
        Res over = search("린넨", "&page=501");
        assertThat(over.status()).isEqualTo(200);
        assertThat(ids(over)).isEmpty();
        assertThat(over.body().get("page").asInt()).isEqualTo(501);
        verify(openSearch, never()).search(any());
    }

    private long shirt(long brandId, String name, int day) {
        return product(brandId, "TOP", "SHIRT", name, 50000, 0, "ON_SALE", day(day));
    }

    private static String day(int day) {
        return "2026-01-%02dT00:00:00Z".formatted(day);
    }

    private Res search(String text, String rest) {
        return client.get(path(text, rest));
    }

    private static String path(String text, String rest) {
        return "/api/products?q=" + encode(text) + rest;
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static List<Long> ids(Res r) {
        List<Long> ids = new ArrayList<>();
        r.body().get("items").forEach(item -> ids.add(item.get("id").asLong()));
        return ids;
    }
}
