package com.fitory.product.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.support.IntegrationTest;
import com.fitory.product.support.TestClient.Res;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class ProductListApiTest extends IntegrationTest {

    private long b;

    @BeforeEach
    void setUp() {
        b = brand("노던 웍스");
    }

    private long shirt(String name, int listPrice, int discountRate, String createdAt) {
        return product(b, "TOP", "SHIRT", name, listPrice, discountRate, "ON_SALE", createdAt);
    }

    private List<Long> ids(Res r) {
        List<Long> ids = new ArrayList<>();
        for (JsonNode item : r.body().get("items")) {
            ids.add(item.get("id").asLong());
        }
        return ids;
    }

    @Test
    void 판매_중인_상품만_최신순으로_나온다() {
        long old = shirt("오래된 셔츠", 50000, 0, "2026-01-01T00:00:00Z");
        long recent = shirt("새 셔츠", 50000, 0, "2026-03-01T00:00:00Z");
        product(b, "TOP", "SHIRT", "내린 셔츠", 50000, 0, "STOPPED", "2026-04-01T00:00:00Z");
        product(b, "OUTER", "COAT", "코트", 200000, 0, "ON_SALE", "2026-04-01T00:00:00Z");

        Res r = client.get("/api/products?category=TOP");

        assertThat(r.status()).isEqualTo(200);
        assertThat(ids(r)).containsExactly(recent, old);
        assertThat(r.body().get("totalCount").asLong()).isEqualTo(2);
        assertThat(r.body().get("totalPages").asInt()).isEqualTo(1);
        assertThat(r.body().get("page").asInt()).isEqualTo(1);
    }

    @Test
    void 목록_항목에_브랜드명과_가격과_대표_이미지와_품절_여부가_들어_있다() {
        long p = shirt("옥스포드 셔츠", 39900, 15, "2026-01-01T00:00:00Z");
        image(p, "SUB", "/images/products/1/sub.svg", 2);
        image(p, "MAIN", "/images/products/1/main.svg", 1);
        variant(p, "M", 1, 0, Map.of());
        variant(p, "L", 2, 3, Map.of());
        long soldOut = shirt("품절 셔츠", 30000, 0, "2026-01-02T00:00:00Z");
        variant(soldOut, "M", 1, 0, Map.of());

        JsonNode items = client.get("/api/products?category=TOP").body().get("items");

        JsonNode second = items.get(1);
        assertThat(second.get("id").asLong()).isEqualTo(p);
        assertThat(second.get("brandName").asString()).isEqualTo("노던 웍스");
        assertThat(second.get("name").asString()).isEqualTo("옥스포드 셔츠");
        assertThat(second.get("mainImage").asString()).isEqualTo("/images/products/1/main.svg");
        assertThat(second.get("listPrice").asInt()).isEqualTo(39900);
        assertThat(second.get("discountRate").asInt()).isEqualTo(15);
        assertThat(second.get("salePrice").asInt()).isEqualTo(33915);
        assertThat(second.get("soldOut").asBoolean()).isFalse();
        assertThat(items.get(0).get("soldOut").asBoolean()).isTrue();
    }

    @Test
    void 가격순은_판매가_기준이고_같은_값이면_번호로_순서를_고정한다() {
        long a = shirt("A", 50000, 20, "2026-01-01T00:00:00Z");   // 40000
        long c = shirt("C", 40000, 0, "2026-01-02T00:00:00Z");    // 40000
        long d = shirt("D", 30000, 0, "2026-01-03T00:00:00Z");    // 30000

        assertThat(ids(client.get("/api/products?category=TOP&sort=price_asc"))).containsExactly(d, a, c);
        assertThat(ids(client.get("/api/products?category=TOP&sort=price_desc"))).containsExactly(c, a, d);
    }

    @Test
    void 할인율순은_할인율이_높은_것부터_나온다() {
        long low = shirt("낮음", 50000, 5, "2026-01-01T00:00:00Z");
        long high = shirt("높음", 50000, 60, "2026-01-02T00:00:00Z");
        long none = shirt("없음", 50000, 0, "2026-01-03T00:00:00Z");
        assertThat(ids(client.get("/api/products?category=TOP&sort=discount_desc"))).containsExactly(high, low, none);
    }

    @Test
    void 세부_유형으로_걸러_낼_수_있다() {
        shirt("셔츠", 50000, 0, "2026-01-01T00:00:00Z");
        long hoodie = product(b, "TOP", "HOODIE", "후드", 60000, 0, "ON_SALE", "2026-01-02T00:00:00Z");
        Res r = client.get("/api/products?category=TOP&subType=HOODIE");
        assertThat(ids(r)).containsExactly(hoodie);
        assertThat(r.body().get("totalCount").asLong()).isEqualTo(1);
    }

    @Test
    void 한_페이지는_20개이고_범위를_넘으면_빈_목록과_전체_페이지_수를_준다() {
        for (int i = 1; i <= 25; i++) {
            shirt("셔츠 " + i, 50000, 0, "2026-01-01T00:00:00Z");
        }
        Res first = client.get("/api/products?category=TOP");
        Res second = client.get("/api/products?category=TOP&page=2");
        Res beyond = client.get("/api/products?category=TOP&page=3");

        assertThat(ids(first)).hasSize(20);
        assertThat(first.body().get("totalPages").asInt()).isEqualTo(2);
        assertThat(ids(second)).hasSize(5).doesNotContainAnyElementsOf(ids(first));
        assertThat(beyond.status()).isEqualTo(200);
        assertThat(ids(beyond)).isEmpty();
        assertThat(beyond.body().get("totalPages").asInt()).isEqualTo(2);
    }

    @Test
    void 상품이_없으면_빈_목록이다() {
        Res r = client.get("/api/products?category=BOTTOM");
        assertThat(r.status()).isEqualTo(200);
        assertThat(ids(r)).isEmpty();
        assertThat(r.body().get("totalPages").asInt()).isZero();
    }

    @Test
    void 조건이_잘못되면_400과_오류_형식을_받는다() {
        assertInvalid("/api/products", "category");
        assertInvalid("/api/products?category=SHOES", "category");
        assertInvalid("/api/products?category=TOP&subType=COAT", "subType");
        assertInvalid("/api/products?category=TOP&sort=popular", "sort");
        assertInvalid("/api/products?category=TOP&page=abc", "page");
        assertInvalid("/api/products?category=TOP&page=0", "page");
        assertInvalid("/api/products?category=TOP&page=-1", "page");
    }

    private void assertInvalid(String path, String field) {
        Res r = client.get(path);
        assertThat(r.status()).as(path).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("INVALID_INPUT");
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo(field);
    }

    @Test
    void 판매량순은_최근_30일_판매량_내림차순이고_같으면_번호_순이다() {
        LocalDate today = LocalDate.now(BusinessTime.ZONE);
        long a = shirt("A", 50000, 0, "2026-01-01T00:00:00Z");
        long c = shirt("C", 50000, 0, "2026-01-02T00:00:00Z");
        long d = shirt("D", 50000, 0, "2026-01-03T00:00:00Z");
        long none = shirt("E", 50000, 0, "2026-01-04T00:00:00Z");
        sales(variant(a, "M", 1, 5, Map.of()), today.toString(), 3);
        sales(variant(c, "M", 1, 5, Map.of()), today.minusDays(29).toString(), 3);
        long dm = variant(d, "M", 1, 5, Map.of());
        sales(dm, today.toString(), 1);
        // 30일 전 판매는 세지 않는다
        sales(dm, today.minusDays(30).toString(), 50);

        Res r = client.get("/api/products?category=TOP&sort=sales_desc");

        assertThat(r.status()).isEqualTo(200);
        assertThat(ids(r)).containsExactly(a, c, d, none);
    }
}
