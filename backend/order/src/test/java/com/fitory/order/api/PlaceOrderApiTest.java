package com.fitory.order.api;

import static com.fitory.order.api.OrderRequests.assertError;
import static com.fitory.order.api.OrderRequests.item;
import static com.fitory.order.api.OrderRequests.place;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient;
import com.fitory.order.support.TestClient.Res;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlaceOrderApiTest extends IntegrationTest {

    private static final String ORDERS = "/api/orders";

    private TestClient member1;
    private final UUID requestId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        givenOrderFixtures();
        member1 = clientFor(1);
    }

    private static List<Map<String, Object>> twoItems() {
        return List.of(item(101, 2), item(102, 1));
    }

    private long orderCount() {
        return jdbc.sql("SELECT count(*) FROM orders").query(Long.class).single();
    }

    private boolean workflowStarted(long orderId) {
        return jdbc.sql("SELECT workflow_started FROM orders WHERE id = ?").param(orderId)
                .query(Boolean.class).single();
    }

    @Test
    void 주문을_만들면_202이고_현재_판매가와_배송지를_복사해_저장하고_워크플로를_시작한다() {
        Res r = member1.post(ORDERS, place(requestId, twoItems(), 7, 52000, true));

        assertThat(r.status()).isEqualTo(202);
        long orderId = r.body().get("orderId").asLong();
        assertThat(orderId).isPositive();

        Map<String, Object> row = jdbc.sql("SELECT * FROM orders WHERE id = ?").param(orderId)
                .query().singleRow();
        assertThat(row.get("request_id")).isEqualTo(requestId);
        assertThat(row.get("status")).isEqualTo("PROCESSING");
        assertThat(row.get("failure_reason")).isNull();
        assertThat(((Number) row.get("member_id")).longValue()).isEqualTo(1);
        assertThat(row.get("items_amount")).isEqualTo(49000);
        assertThat(row.get("shipping_fee")).isEqualTo(3000);
        assertThat(row.get("total_amount")).isEqualTo(52000);
        assertThat(row.get("from_cart")).isEqualTo(true);
        assertThat(row.get("workflow_started")).isEqualTo(true);
        assertThat(row.get("recipient")).isEqualTo("홍길동");
        assertThat(row.get("phone")).isEqualTo("01012345678");
        assertThat(row.get("zipcode")).isEqualTo("04524");
        assertThat(row.get("address1")).isEqualTo("서울시 중구 세종대로 110");
        assertThat(row.get("address2")).isEqualTo("101호");

        List<Map<String, Object>> lines = jdbc.sql("SELECT * FROM order_lines WHERE order_id = ? ORDER BY id")
                .param(orderId).query().listOfRows();
        assertThat(lines).hasSize(2);
        Map<String, Object> first = lines.getFirst();
        assertThat(((Number) first.get("product_id")).longValue()).isEqualTo(1010);
        assertThat(((Number) first.get("variant_id")).longValue()).isEqualTo(101);
        assertThat(first.get("brand_name")).isEqualTo("브랜드101");
        assertThat(first.get("product_name")).isEqualTo("상품101");
        assertThat(first.get("size_label")).isEqualTo("M");
        assertThat(first.get("image_path")).isEqualTo("/images/products/1010/main.svg");
        assertThat(first.get("unit_price")).isEqualTo(20000);
        assertThat(first.get("quantity")).isEqualTo(2);
        assertThat(((Number) lines.get(1).get("variant_id")).longValue()).isEqualTo(102);
        assertThat(lines.get(1).get("unit_price")).isEqualTo(9000);
        assertThat(lines.get(1).get("quantity")).isEqualTo(1);

        assertThat(starter.started()).containsExactly(orderId);
    }

    @Test
    void 같은_요청_번호로_다시_보내면_처음_주문_번호를_돌려주고_새로_만들지_않는다() {
        long first = member1.post(ORDERS, place(requestId, twoItems(), 7, 52000, true)).body().get("orderId").asLong();

        Res again = member1.post(ORDERS, place(requestId, twoItems(), 7, 52000, true));

        assertThat(again.status()).isEqualTo(202);
        assertThat(again.body().get("orderId").asLong()).isEqualTo(first);
        assertThat(orderCount()).isEqualTo(1);
        assertThat(starter.started()).containsExactly(first);
    }

    @Test
    void 화면의_결제_금액과_다시_계산한_금액이_다르면_409이고_새_주문서를_돌려준다() {
        Res r = member1.post(ORDERS, place(requestId, twoItems(), 7, 50000, true));

        assertError(r, 409, "PRICE_CHANGED");
        assertThat(r.body().get("detail").get("totalAmount").asInt()).isEqualTo(52000);
        assertThat(r.body().get("detail").get("itemsAmount").asInt()).isEqualTo(49000);
        assertThat(r.body().get("detail").get("lines").size()).isEqualTo(2);
        assertThat(orderCount()).isZero();
        assertThat(starter.started()).isEmpty();
    }

    @Test
    void 배송지가_없으면_404이다() {
        assertError(member1.post(ORDERS, place(requestId, twoItems(), 99, 52000, true)), 404, "ADDRESS_NOT_FOUND");
        assertThat(orderCount()).isZero();
    }

    @Test
    void 판매_중지_옵션이_있으면_409이다() {
        Res r = member1.post(ORDERS, place(requestId, List.of(item(104, 1)), 7, 33000, false));

        assertError(r, 409, "PRODUCT_NOT_AVAILABLE");
        assertThat(r.body().get("detail").get("variantIds").get(0).asLong()).isEqualTo(104);
        assertThat(orderCount()).isZero();
    }

    @Test
    void product나_member가_응답하지_않으면_503이다() {
        catalog.down(true);
        assertError(member1.post(ORDERS, place(requestId, twoItems(), 7, 52000, true)), 503, "DEPENDENCY_UNAVAILABLE");

        catalog.down(false);
        addressBook.down(true);
        assertError(member1.post(ORDERS, place(requestId, twoItems(), 7, 52000, true)), 503, "DEPENDENCY_UNAVAILABLE");
        assertThat(orderCount()).isZero();
    }

    @Test
    void 워크플로_시작에_실패해도_202이고_시작하지_않은_것으로_남는다() {
        starter.failNext(true);

        Res r = member1.post(ORDERS, place(requestId, twoItems(), 7, 52000, true));

        assertThat(r.status()).isEqualTo(202);
        long orderId = r.body().get("orderId").asLong();
        assertThat(workflowStarted(orderId)).isFalse();
        assertThat(starter.started()).isEmpty();
    }

    @Test
    void 품절_옵션만_있어도_주문은_만들어진다() {
        Res r = member1.post(ORDERS, place(requestId, List.of(item(103, 1)), 7, 18000, false));

        assertThat(r.status()).isEqualTo(202);
        assertThat(orderCount()).isEqualTo(1);
    }

    @Test
    void 다른_회원의_요청_번호로_보내면_400이다() {
        member1.post(ORDERS, place(requestId, twoItems(), 7, 52000, true));
        addressBook.put(2, 8, HOME);

        assertError(clientFor(2).post(ORDERS, place(requestId, twoItems(), 8, 52000, true)), 400, "INVALID_INPUT");
        assertThat(orderCount()).isEqualTo(1);
    }

    @Test
    void 요청_번호나_배송지가_없거나_품목이_틀리면_400이다() {
        Map<String, Object> noRequestId = new HashMap<>(place(requestId, twoItems(), 7, 52000, true));
        noRequestId.remove("requestId");
        Map<String, Object> noAddress = new HashMap<>(place(requestId, twoItems(), 7, 52000, true));
        noAddress.remove("addressId");

        assertError(member1.post(ORDERS, noRequestId), 400, "INVALID_INPUT");
        assertError(member1.post(ORDERS, noAddress), 400, "INVALID_INPUT");
        assertError(member1.post(ORDERS, place(requestId, List.of(), 7, 0, false)), 400, "INVALID_INPUT");
        assertError(member1.post(ORDERS, place(requestId, List.of(item(101, 1), item(101, 1)), 7, 43000, false)),
                400, "INVALID_INPUT");
        assertThat(orderCount()).isZero();
    }
}
