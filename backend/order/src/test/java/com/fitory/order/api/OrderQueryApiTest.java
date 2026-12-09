package com.fitory.order.api;

import static com.fitory.order.api.OrderRequests.assertError;
import static com.fitory.order.api.OrderRequests.item;
import static com.fitory.order.api.OrderRequests.place;
import static com.fitory.order.api.OrderRequests.preview;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient;
import com.fitory.order.support.TestClient.Res;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class OrderQueryApiTest extends IntegrationTest {

    private static final String ORDERS = "/api/orders";

    private TestClient member1;

    @BeforeEach
    void setUp() {
        givenOrderFixtures();
        member1 = clientFor(1);
    }

    private long placeTwoLines(TestClient c, long addressId) {
        Res r = c.post(ORDERS, place(UUID.randomUUID(), List.of(item(101, 2), item(102, 1)), addressId, 52000, true));
        assertThat(r.status()).isEqualTo(202);
        return r.body().get("orderId").asLong();
    }

    private long placeOneLine(TestClient c) {
        Res r = c.post(ORDERS, place(UUID.randomUUID(), List.of(item(102, 1)), 7, 12000, false));
        assertThat(r.status()).isEqualTo(202);
        return r.body().get("orderId").asLong();
    }

    @Test
    void 주문_상세는_주문_당시_금액과_배송지와_품목을_보여_준다() {
        long orderId = placeTwoLines(member1, 7);

        Res r = member1.get(ORDERS + "/" + orderId);

        assertThat(r.status()).isEqualTo(200);
        JsonNode o = r.body();
        assertThat(o.get("id").asLong()).isEqualTo(orderId);
        assertThat(o.get("status").asString()).isEqualTo("PROCESSING");
        assertThat(o.get("failureReason").isNull()).isTrue();
        assertThat(o.get("itemsAmount").asInt()).isEqualTo(49000);
        assertThat(o.get("shippingFee").asInt()).isEqualTo(3000);
        assertThat(o.get("totalAmount").asInt()).isEqualTo(52000);
        assertThat(o.get("recipient").asString()).isEqualTo("홍길동");
        assertThat(o.get("phone").asString()).isEqualTo("01012345678");
        assertThat(o.get("zipcode").asString()).isEqualTo("04524");
        assertThat(o.get("address1").asString()).isEqualTo("서울시 중구 세종대로 110");
        assertThat(o.get("address2").asString()).isEqualTo("101호");
        assertThat(o.get("createdAt").asString()).isNotBlank();

        JsonNode lines = o.get("lines");
        assertThat(lines.size()).isEqualTo(2);
        JsonNode first = lines.get(0);
        assertThat(first.get("variantId").asLong()).isEqualTo(101);
        assertThat(first.get("productId").asLong()).isEqualTo(1010);
        assertThat(first.get("brandName").asString()).isEqualTo("브랜드101");
        assertThat(first.get("productName").asString()).isEqualTo("상품101");
        assertThat(first.get("sizeLabel").asString()).isEqualTo("M");
        assertThat(first.get("imagePath").asString()).isEqualTo("/images/products/1010/main.svg");
        assertThat(first.get("unitPrice").asInt()).isEqualTo(20000);
        assertThat(first.get("quantity").asInt()).isEqualTo(2);
        assertThat(first.get("lineAmount").asInt()).isEqualTo(40000);
        assertThat(lines.get(1).get("variantId").asLong()).isEqualTo(102);
        assertThat(lines.get(1).get("lineAmount").asInt()).isEqualTo(9000);
        assertThat(o.get("cancellable").asBoolean()).isFalse();
        assertThat(o.get("cancellations").isArray()).isTrue();
        assertThat(o.get("cancellations").size()).isZero();
    }

    @Test
    void 확정된_주문은_취소할_수_있다고_보여_준다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 20000, 2));

        JsonNode o = member1.get(ORDERS + "/" + orderId).body();

        assertThat(o.get("status").asString()).isEqualTo("CONFIRMED");
        assertThat(o.get("cancellable").asBoolean()).isTrue();
        assertThat(o.get("cancellations").size()).isZero();
        assertThat(o.get("lines").get(0).get("cancellableQuantity").asInt()).isEqualTo(2);
    }

    @Test
    void 주문_상세는_상품_가격이_바뀌어도_주문_당시_값이다() {
        long orderId = placeTwoLines(member1, 7);
        catalog.put(variantInfo(101, 25000, "ON_SALE", "AVAILABLE"));

        JsonNode o = member1.get(ORDERS + "/" + orderId).body();

        assertThat(o.get("lines").get(0).get("unitPrice").asInt()).isEqualTo(20000);
        assertThat(o.get("totalAmount").asInt()).isEqualTo(52000);
    }

    @Test
    void 남의_주문이나_없는_주문은_404이다() {
        long orderId = placeTwoLines(member1, 7);

        assertError(clientFor(2).get(ORDERS + "/" + orderId), 404, "ORDER_NOT_FOUND");
        assertError(member1.get(ORDERS + "/999"), 404, "ORDER_NOT_FOUND");
    }

    @Test
    void 주문내역은_최신순으로_한_페이지에_10개씩_보여_준다() {
        // 홀수 번째는 두 줄(101, 102), 짝수 번째는 한 줄(102)
        long[] ids = new long[13];
        for (int k = 1; k <= 12; k++) {
            ids[k] = k % 2 == 1 ? placeTwoLines(member1, 7) : placeOneLine(member1);
        }
        addressBook.put(2, 8, HOME);
        placeTwoLines(clientFor(2), 8);

        Res page1 = member1.get(ORDERS + "?page=1");
        assertThat(page1.status()).isEqualTo(200);
        assertThat(page1.body().get("totalCount").asLong()).isEqualTo(12);
        assertThat(page1.body().get("totalPages").asInt()).isEqualTo(2);
        assertThat(page1.body().get("page").asInt()).isEqualTo(1);
        JsonNode items = page1.body().get("items");
        assertThat(items.size()).isEqualTo(10);
        for (int i = 0; i < 10; i++) {
            assertThat(items.get(i).get("id").asLong()).isEqualTo(ids[12 - i]);
        }
        JsonNode newest = items.get(0);
        assertThat(newest.get("status").asString()).isEqualTo("PROCESSING");
        assertThat(newest.get("failureReason").isNull()).isTrue();
        assertThat(newest.get("totalAmount").asInt()).isEqualTo(12000);
        assertThat(newest.get("createdAt").asString()).isNotBlank();
        assertThat(newest.get("firstProductName").asString()).isEqualTo("상품102");
        assertThat(newest.get("lineCount").asInt()).isEqualTo(1);
        assertThat(newest.get("partiallyCancelled").asBoolean()).isFalse();
        JsonNode second = items.get(1);
        assertThat(second.get("totalAmount").asInt()).isEqualTo(52000);
        assertThat(second.get("firstProductName").asString()).isEqualTo("상품101");
        assertThat(second.get("lineCount").asInt()).isEqualTo(2);

        Res page2 = member1.get(ORDERS + "?page=2");
        assertThat(page2.body().get("page").asInt()).isEqualTo(2);
        assertThat(page2.body().get("items").size()).isEqualTo(2);
        assertThat(page2.body().get("items").get(0).get("id").asLong()).isEqualTo(ids[2]);
        assertThat(page2.body().get("items").get(1).get("id").asLong()).isEqualTo(ids[1]);

        Res page3 = member1.get(ORDERS + "?page=3");
        assertThat(page3.status()).isEqualTo(200);
        assertThat(page3.body().get("items").size()).isZero();
        assertThat(page3.body().get("totalCount").asLong()).isEqualTo(12);
    }

    @Test
    void 페이지를_주지_않으면_첫_페이지다() {
        placeTwoLines(member1, 7);

        Res r = member1.get(ORDERS);

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("page").asInt()).isEqualTo(1);
        assertThat(r.body().get("items").size()).isEqualTo(1);
    }

    @Test
    void 페이지가_1_미만이거나_숫자가_아니면_400이다() {
        Res zero = member1.get(ORDERS + "?page=0");
        assertError(zero, 400, "INVALID_INPUT");
        assertThat(zero.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("page");

        Res text = member1.get(ORDERS + "?page=abc");
        assertError(text, 400, "INVALID_INPUT");
        assertThat(text.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("page");
    }

    @Test
    void 로그인하지_않으면_네_주소_모두_401이다() {
        TestClient anonymous = newClient();
        Map<String, Object> body = place(UUID.randomUUID(), List.of(item(101, 1)), 7, 23000, false);

        assertError(anonymous.post(ORDERS + "/preview", preview(List.of(item(101, 1)))), 401, "LOGIN_REQUIRED");
        assertError(anonymous.post(ORDERS, body), 401, "LOGIN_REQUIRED");
        assertError(anonymous.get(ORDERS + "/1"), 401, "LOGIN_REQUIRED");
        assertError(anonymous.get(ORDERS), 401, "LOGIN_REQUIRED");
    }
}
