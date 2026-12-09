package com.fitory.order.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient;
import com.fitory.order.support.TestClient.Res;
import com.fitory.order.support.TestKeys;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class CartApiTest extends IntegrationTest {

    private static final String CART = "/api/carts/me";
    private static final String ITEMS = "/api/carts/me/items";

    private TestClient member1;
    private TestClient member2;

    @BeforeEach
    void setUp() {
        catalog.put(variantInfo(101, 45000, "ON_SALE", "AVAILABLE"));
        catalog.put(variantInfo(102, 9000, "ON_SALE", "LOW"));
        catalog.put(variantInfo(103, 15000, "ON_SALE", "SOLD_OUT"));
        catalog.put(variantInfo(104, 30000, "STOPPED", "AVAILABLE"));
        member1 = clientFor(1);
        member2 = clientFor(2);
    }

    private static Map<String, Object> item(Object variantId, Object quantity) {
        Map<String, Object> body = new HashMap<>();
        body.put("variantId", variantId);
        body.put("quantity", quantity);
        return body;
    }

    private long add(TestClient c, long variantId, int quantity) {
        Res r = c.post(ITEMS, item(variantId, quantity));
        assertThat(r.status()).isEqualTo(201);
        return r.body().get("id").asLong();
    }

    private void insertCartItem(long memberId, long variantId, int quantity) {
        jdbc.sql("""
                INSERT INTO cart_items (member_id, variant_id, quantity, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())""")
                .params(memberId, variantId, quantity).update();
    }

    private JsonNode items(TestClient c) {
        Res r = c.get(CART);
        assertThat(r.status()).isEqualTo(200);
        return r.body().get("items");
    }

    private static void assertError(Res r, int status, String code) {
        assertThat(r.status()).isEqualTo(status);
        assertThat(r.body().get("code").asString()).isEqualTo(code);
    }

    @Test
    void 로그인하지_않았거나_토큰이_만료되면_401이다() {
        assertError(newClient().get(CART), 401, "LOGIN_REQUIRED");

        TestClient expired = newClient();
        expired.cookie(TestKeys.expiredCookieFor(1));
        assertError(expired.get(CART), 401, "LOGIN_REQUIRED");
    }

    @Test
    void 담으면_201이고_조회하면_상품_정보와_금액이_붙는다() {
        Res r = member1.post(ITEMS, item(101, 2));
        assertThat(r.status()).isEqualTo(201);
        assertThat(r.body().get("id").asLong()).isPositive();
        assertThat(r.body().get("variantId").asLong()).isEqualTo(101);
        assertThat(r.body().get("quantity").asInt()).isEqualTo(2);

        JsonNode items = items(member1);
        assertThat(items.size()).isEqualTo(1);
        JsonNode line = items.get(0);
        assertThat(line.get("id").asLong()).isEqualTo(r.body().get("id").asLong());
        assertThat(line.get("variantId").asLong()).isEqualTo(101);
        assertThat(line.get("quantity").asInt()).isEqualTo(2);
        assertThat(line.get("productId").asLong()).isEqualTo(1010);
        assertThat(line.get("brandName").asString()).isEqualTo("브랜드101");
        assertThat(line.get("productName").asString()).isEqualTo("상품101");
        assertThat(line.get("sizeLabel").asString()).isEqualTo("M");
        assertThat(line.get("mainImage").asString()).isEqualTo("/images/products/1010/main.svg");
        assertThat(line.get("salePrice").asInt()).isEqualTo(45000);
        assertThat(line.get("lineAmount").asInt()).isEqualTo(90000);
        assertThat(line.get("stockStatus").asString()).isEqualTo("AVAILABLE");
        assertThat(line.get("remaining").isNull()).isTrue();
        assertThat(line.get("available").asBoolean()).isTrue();
    }

    @Test
    void 장바구니는_최근_담은_순이다() {
        add(member1, 101, 1);
        add(member1, 102, 1);

        JsonNode items = items(member1);
        assertThat(items.get(0).get("variantId").asLong()).isEqualTo(102);
        assertThat(items.get(1).get("variantId").asLong()).isEqualTo(101);
        assertThat(items.get(0).get("remaining").asInt()).isEqualTo(3);
    }

    @Test
    void 같은_옵션을_다시_담으면_수량을_더하고_10을_넘으면_거부한다() {
        add(member1, 101, 2);

        Res more = member1.post(ITEMS, item(101, 3));
        assertThat(more.status()).isEqualTo(201);
        assertThat(more.body().get("quantity").asInt()).isEqualTo(5);

        assertError(member1.post(ITEMS, item(101, 6)), 400, "CART_LIMIT_EXCEEDED");
        JsonNode items = items(member1);
        assertThat(items.size()).isEqualTo(1);
        assertThat(items.get(0).get("quantity").asInt()).isEqualTo(5);
    }

    @Test
    void 서로_다른_옵션은_50줄까지_담는다() {
        for (long v = 1; v <= 50; v++) {
            insertCartItem(1, 1000 + v, 1);
        }
        catalog.put(variantInfo(2000, 10000, "ON_SALE", "AVAILABLE"));

        assertError(member1.post(ITEMS, item(2000, 1)), 400, "CART_LIMIT_EXCEEDED");
    }

    @Test
    void 판매_중지이거나_없는_옵션은_담을_수_없다() {
        Res stopped = member1.post(ITEMS, item(104, 1));
        assertError(stopped, 409, "PRODUCT_NOT_AVAILABLE");
        assertThat(stopped.body().get("detail").get("variantIds").get(0).asLong()).isEqualTo(104);
        assertThat(stopped.body().get("detail").get("variantIds").size()).isEqualTo(1);

        Res missing = member1.post(ITEMS, item(999, 1));
        assertError(missing, 409, "PRODUCT_NOT_AVAILABLE");
        assertThat(missing.body().get("detail").get("variantIds").get(0).asLong()).isEqualTo(999);

        assertThat(items(member1).size()).isZero();
    }

    @Test
    void 수량이_1에서_10이_아니거나_옵션_번호가_없으면_400이다() {
        assertError(member1.post(ITEMS, item(101, 0)), 400, "INVALID_INPUT");
        assertError(member1.post(ITEMS, item(101, 11)), 400, "INVALID_INPUT");
        assertError(member1.post(ITEMS, item(101, "abc")), 400, "INVALID_INPUT");
        assertError(member1.post(ITEMS, item(null, 1)), 400, "INVALID_INPUT");
        assertThat(items(member1).size()).isZero();
    }

    @Test
    void 수량을_바꾼다_남의_줄은_404이고_범위_밖은_400이다() {
        long id = add(member1, 101, 2);

        Res changed = member1.patch(ITEMS + "/" + id, Map.of("quantity", 7));
        assertThat(changed.status()).isEqualTo(200);
        assertThat(changed.body().get("id").asLong()).isEqualTo(id);
        assertThat(changed.body().get("variantId").asLong()).isEqualTo(101);
        assertThat(changed.body().get("quantity").asInt()).isEqualTo(7);

        assertError(member2.patch(ITEMS + "/" + id, Map.of("quantity", 3)), 404, "CART_ITEM_NOT_FOUND");
        assertError(member1.patch(ITEMS + "/" + id, Map.of("quantity", 11)), 400, "INVALID_INPUT");
        assertThat(items(member1).get(0).get("quantity").asInt()).isEqualTo(7);
    }

    @Test
    void 삭제하면_204이고_남의_줄은_404이다() {
        long id = add(member1, 101, 2);

        assertError(member2.delete(ITEMS + "/" + id, null), 404, "CART_ITEM_NOT_FOUND");
        assertThat(items(member1).size()).isEqualTo(1);

        assertThat(member1.delete(ITEMS + "/" + id, null).status()).isEqualTo(204);
        assertThat(items(member1).size()).isZero();
        assertError(member1.delete(ITEMS + "/" + id, null), 404, "CART_ITEM_NOT_FOUND");
    }

    @Test
    void product가_모르는_옵션은_줄이_남고_상품_정보_없이_주문할_수_없다() {
        add(member1, 101, 2);
        catalog.remove(101);

        JsonNode items = items(member1);
        assertThat(items.size()).isEqualTo(1);
        JsonNode line = items.get(0);
        assertThat(line.get("variantId").asLong()).isEqualTo(101);
        assertThat(line.get("quantity").asInt()).isEqualTo(2);
        assertThat(line.get("productName").isNull()).isTrue();
        assertThat(line.get("salePrice").isNull()).isTrue();
        assertThat(line.get("lineAmount").isNull()).isTrue();
        assertThat(line.get("available").asBoolean()).isFalse();
    }

    @Test
    void 품절이거나_판매_중지된_옵션은_주문할_수_없는_줄로_보인다() {
        insertCartItem(1, 103, 1);
        insertCartItem(1, 104, 1);

        for (JsonNode line : items(member1)) {
            assertThat(line.get("available").asBoolean()).isFalse();
            if (line.get("variantId").asLong() == 103) {
                assertThat(line.get("stockStatus").asString()).isEqualTo("SOLD_OUT");
                assertThat(line.get("remaining").asInt()).isZero();
            }
        }
    }

    @Test
    void product가_응답하지_않으면_503이다() {
        insertCartItem(1, 101, 1);
        catalog.down(true);

        assertError(member1.get(CART), 503, "DEPENDENCY_UNAVAILABLE");
        assertError(member1.post(ITEMS, item(102, 1)), 503, "DEPENDENCY_UNAVAILABLE");
    }

    @Test
    void 다른_회원의_장바구니는_보이지_않는다() {
        add(member1, 101, 2);

        assertThat(items(member2).size()).isZero();
    }
}
