package com.fitory.order.api;

import static com.fitory.order.api.OrderRequests.assertError;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient;
import com.fitory.order.support.TestClient.Res;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class CancellationApiTest extends IntegrationTest {

    private TestClient member1;

    @BeforeEach
    void setUp() {
        member1 = clientFor(1);
    }

    private static String cancellations(long orderId) {
        return "/api/orders/" + orderId + "/cancellations";
    }

    private static Map<String, Object> line(Object orderLineId, Object quantity) {
        Map<String, Object> l = new HashMap<>();
        l.put("orderLineId", orderLineId);
        l.put("quantity", quantity);
        return l;
    }

    private static Map<String, Object> cancel(List<Map<String, Object>> lines, Object reasonCode, Object reasonDetail) {
        Map<String, Object> body = new HashMap<>();
        body.put("lines", lines);
        body.put("reasonCode", reasonCode);
        body.put("reasonDetail", reasonDetail);
        return body;
    }

    private static Map<String, Object> changedMind(long orderLineId, int quantity) {
        return cancel(List.of(line(orderLineId, quantity)), "CHANGED_MIND", null);
    }

    private static Map<String, Object> previewBody(List<Map<String, Object>> lines) {
        return Map.of("lines", lines);
    }

    /** 30,000원 × 2개 한 줄인 회원 1의 확정 주문. */
    private long order60000() {
        return insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
    }

    private int cancelRequested(long lineId) {
        return jdbc.sql("SELECT cancel_requested_quantity FROM order_lines WHERE id = ?")
                .param(lineId).query(Integer.class).single();
    }

    private long cancellationCount() {
        return jdbc.sql("SELECT count(*) FROM order_cancellations").query(Long.class).single();
    }

    private static void assertFieldError(Res r, String field) {
        assertError(r, 400, "INVALID_INPUT");
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo(field);
    }

    @Test
    void C1_확정된_주문의_수량_일부를_취소_신청한다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();

        Res r = member1.post(cancellations(orderId), changedMind(lineId, 1));

        assertThat(r.status()).isEqualTo(201);
        JsonNode c = r.body();
        assertThat(c.get("id").asLong()).isPositive();
        assertThat(c.get("status").asString()).isEqualTo("REQUESTED");
        assertThat(c.get("reasonCode").asString()).isEqualTo("CHANGED_MIND");
        assertThat(c.get("reasonDetail").isNull()).isTrue();
        assertThat(c.get("refundAmount").asInt()).isEqualTo(27000);
        assertThat(c.get("shippingFeeDeducted").asBoolean()).isTrue();
        assertThat(c.get("rejectReason").isNull()).isTrue();
        assertThat(c.get("requestedAt").asString()).isNotBlank();
        assertThat(c.get("decidedAt").isNull()).isTrue();
        assertThat(c.get("completedAt").isNull()).isTrue();
        assertThat(c.get("lines").size()).isEqualTo(1);
        assertThat(c.get("lines").get(0).get("orderLineId").asLong()).isEqualTo(lineId);
        assertThat(c.get("lines").get(0).get("quantity").asInt()).isEqualTo(1);
        assertThat(cancelRequested(lineId)).isEqualTo(1);

        JsonNode detail = member1.get("/api/orders/" + orderId).body();
        assertThat(detail.get("lines").get(0).get("cancellableQuantity").asInt()).isEqualTo(1);
        assertThat(detail.get("cancellable").asBoolean()).isFalse();
    }

    @Test
    void C1b_기타_사유는_상세_사유를_저장한다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();

        Res r = member1.post(cancellations(orderId), cancel(List.of(line(lineId, 1)), "OTHER", "선물용"));

        assertThat(r.status()).isEqualTo(201);
        assertThat(r.body().get("reasonCode").asString()).isEqualTo("OTHER");
        assertThat(r.body().get("reasonDetail").asString()).isEqualTo("선물용");
    }

    @Test
    void C1c_기타가_아닌_사유의_상세_사유는_저장하지_않는다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();

        Res r = member1.post(cancellations(orderId), cancel(List.of(line(lineId, 1)), "WRONG_PRODUCT", "무시됨"));

        assertThat(r.status()).isEqualTo(201);
        assertThat(r.body().get("reasonDetail").isNull()).isTrue();
    }

    @Test
    void C2_확정되지_않았거나_이미_취소된_주문은_409이다() {
        long processing = order60000();
        jdbc.sql("UPDATE orders SET status = 'PROCESSING' WHERE id = ?").param(processing).update();
        long failed = order60000();
        jdbc.sql("UPDATE orders SET status = 'FAILED', failure_reason = 'TIMEOUT' WHERE id = ?").param(failed).update();
        long cancelled = order60000();
        jdbc.sql("UPDATE orders SET status = 'CANCELLED' WHERE id = ?").param(cancelled).update();

        for (long orderId : new long[] {processing, failed, cancelled}) {
            long lineId = lineIds(orderId).getFirst();
            assertError(member1.post(cancellations(orderId), changedMind(lineId, 1)), 409, "ORDER_NOT_CANCELLABLE");
            assertError(member1.post(cancellations(orderId) + "/preview", previewBody(List.of(line(lineId, 1)))),
                    409, "ORDER_NOT_CANCELLABLE");
        }
        assertThat(cancellationCount()).isZero();
    }

    @Test
    void C3_진행_중인_취소가_있으면_다른_줄도_신청할_수_없다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2), new LineSpec(102, 10000, 1));
        List<Long> lineIds = lineIds(orderId);
        assertThat(member1.post(cancellations(orderId), changedMind(lineIds.get(0), 1)).status()).isEqualTo(201);

        assertError(member1.post(cancellations(orderId), changedMind(lineIds.get(1), 1)), 409, "CANCELLATION_IN_PROGRESS");
        assertThat(cancellationCount()).isEqualTo(1);
    }

    @Test
    void C4_수량이_1보다_작거나_신청_가능_수량보다_크면_400이다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();

        for (int quantity : new int[] {3, 0, -1}) {
            assertError(member1.post(cancellations(orderId), changedMind(lineId, quantity)), 400, "CANCEL_QUANTITY_EXCEEDED");
        }
        assertThat(cancellationCount()).isZero();
        assertThat(cancelRequested(lineId)).isZero();
    }

    @Test
    void C5_입력이_올바르지_않으면_400이다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();
        long otherOrderLine = lineIds(order60000()).getFirst();
        String path = cancellations(orderId);

        assertFieldError(member1.post(path, cancel(List.of(line(lineId, 1)), "OTHER", null)), "reasonDetail");
        assertFieldError(member1.post(path, cancel(List.of(line(lineId, 1)), "OTHER", "  ")), "reasonDetail");
        assertFieldError(member1.post(path, cancel(List.of(line(lineId, 1)), "OTHER", "가".repeat(201))), "reasonDetail");
        assertFieldError(member1.post(path, cancel(List.of(line(lineId, 1), line(lineId, 1)), "CHANGED_MIND", null)),
                "lines");
        assertFieldError(member1.post(path, cancel(List.of(line(otherOrderLine, 1)), "CHANGED_MIND", null)), "lines");
        assertFieldError(member1.post(path, cancel(List.of(), "CHANGED_MIND", null)), "lines");
        assertFieldError(member1.post(path, cancel(List.of(line(lineId, 1)), null, null)), "reasonCode");
        assertError(member1.post(path, cancel(List.of(line(lineId, 1)), "NOPE", null)), 400, "INVALID_INPUT");
        assertThat(cancellationCount()).isZero();
    }

    @Test
    void C6_남의_주문은_신청과_미리보기가_404이고_남의_취소는_철회할_수_없다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();
        TestClient member2 = clientFor(2);

        assertError(member2.post(cancellations(orderId), changedMind(lineId, 1)), 404, "ORDER_NOT_FOUND");
        assertError(member2.post(cancellations(orderId) + "/preview", previewBody(List.of(line(lineId, 1)))),
                404, "ORDER_NOT_FOUND");
        assertError(member1.post(cancellations(999), changedMind(lineId, 1)), 404, "ORDER_NOT_FOUND");

        long cancellationId = member1.post(cancellations(orderId), changedMind(lineId, 1)).body().get("id").asLong();
        assertError(member2.post(cancellations(orderId) + "/" + cancellationId + "/withdraw", null),
                404, "CANCELLATION_NOT_FOUND");
        assertError(member1.post(cancellations(orderId) + "/999/withdraw", null), 404, "CANCELLATION_NOT_FOUND");
        assertThat(cancelRequested(lineId)).isEqualTo(1);
    }

    @Test
    void C7_같은_주문에_동시에_신청하면_하나만_성공한다() throws Exception {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = List.of(
                    pool.submit(() -> {
                        TestClient c = clientFor(1);
                        ready.countDown();
                        go.await();
                        return c.post(cancellations(orderId), changedMind(lineId, 1)).status();
                    }),
                    pool.submit(() -> {
                        TestClient c = clientFor(1);
                        ready.countDown();
                        go.await();
                        return c.post(cancellations(orderId), changedMind(lineId, 1)).status();
                    }));
            ready.await();
            go.countDown();

            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdownNow();
        }
        assertThat(cancellationCount()).isEqualTo(1);
        assertThat(cancelRequested(lineId)).isEqualTo(1);
    }

    @Test
    void C8_신청을_철회하면_잡아_둔_수량을_풀고_다시_신청할_수_있다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();
        long cancellationId = member1.post(cancellations(orderId), changedMind(lineId, 1)).body().get("id").asLong();

        Res r = member1.post(cancellations(orderId) + "/" + cancellationId + "/withdraw", null);

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("id").asLong()).isEqualTo(cancellationId);
        assertThat(r.body().get("status").asString()).isEqualTo("WITHDRAWN");
        assertThat(r.body().get("decidedAt").asString()).isNotBlank();
        assertThat(cancelRequested(lineId)).isZero();
        assertThat(member1.post(cancellations(orderId), changedMind(lineId, 2)).status()).isEqualTo(201);
    }

    @Test
    void C8b_이미_철회한_신청은_다시_철회할_수_없다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();
        long cancellationId = member1.post(cancellations(orderId), changedMind(lineId, 1)).body().get("id").asLong();
        String withdraw = cancellations(orderId) + "/" + cancellationId + "/withdraw";
        assertThat(member1.post(withdraw, null).status()).isEqualTo(200);

        assertError(member1.post(withdraw, null), 409, "CANCELLATION_ALREADY_DECIDED");
        assertThat(cancelRequested(lineId)).isZero();
    }

    @Test
    void C12_미리보기는_환불_예정액을_계산하고_저장하지_않는다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();

        Res r = member1.post(cancellations(orderId) + "/preview", previewBody(List.of(line(lineId, 1))));

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("cancelItemsAmount").asInt()).isEqualTo(30000);
        assertThat(r.body().get("refundAmount").asInt()).isEqualTo(27000);
        assertThat(r.body().get("shippingFeeDeducted").asBoolean()).isTrue();
        assertThat(cancellationCount()).isZero();
        assertThat(cancelRequested(lineId)).isZero();
    }

    @Test
    void C12b_진행_중인_취소가_있으면_미리보기도_409이다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();
        member1.post(cancellations(orderId), changedMind(lineId, 1));

        assertError(member1.post(cancellations(orderId) + "/preview", previewBody(List.of(line(lineId, 1)))),
                409, "CANCELLATION_IN_PROGRESS");
    }

    @Test
    void L1_주문내역은_일부_취소된_주문을_표시한다() {
        long partial = order60000();
        long untouched = order60000();
        jdbc.sql("UPDATE order_lines SET cancelled_quantity = 1 WHERE order_id = ?").param(partial).update();

        JsonNode items = member1.get("/api/orders").body().get("items");

        assertThat(items.size()).isEqualTo(2);
        for (JsonNode item : items) {
            boolean expected = item.get("id").asLong() == partial;
            assertThat(item.get("partiallyCancelled").asBoolean()).isEqualTo(expected);
        }
        assertThat(untouched).isNotEqualTo(partial);
    }

    @Test
    void L2_주문_상세는_줄별_취소_수량과_취소_건을_보여_준다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();
        long cancellationId = member1.post(cancellations(orderId), changedMind(lineId, 1)).body().get("id").asLong();

        JsonNode detail = member1.get("/api/orders/" + orderId).body();

        JsonNode first = detail.get("lines").get(0);
        assertThat(first.get("orderLineId").asLong()).isEqualTo(lineId);
        assertThat(first.get("cancelledQuantity").asInt()).isZero();
        assertThat(first.get("cancelRequestedQuantity").asInt()).isEqualTo(1);
        assertThat(first.get("cancellableQuantity").asInt()).isEqualTo(1);
        assertThat(detail.get("cancellations").size()).isEqualTo(1);
        JsonNode c = detail.get("cancellations").get(0);
        assertThat(c.get("id").asLong()).isEqualTo(cancellationId);
        assertThat(c.get("status").asString()).isEqualTo("REQUESTED");
        assertThat(c.get("lines").get(0).get("orderLineId").asLong()).isEqualTo(lineId);
        assertThat(detail.get("cancellable").asBoolean()).isFalse();
    }

    @Test
    void L2b_취소_건은_최신순이다() {
        long orderId = order60000();
        long lineId = lineIds(orderId).getFirst();
        long first = member1.post(cancellations(orderId), changedMind(lineId, 1)).body().get("id").asLong();
        member1.post(cancellations(orderId) + "/" + first + "/withdraw", null);
        long second = member1.post(cancellations(orderId), changedMind(lineId, 2)).body().get("id").asLong();

        JsonNode list = member1.get("/api/orders/" + orderId).body().get("cancellations");

        assertThat(list.size()).isEqualTo(2);
        assertThat(list.get(0).get("id").asLong()).isEqualTo(second);
        assertThat(list.get(1).get("id").asLong()).isEqualTo(first);
    }

    @Test
    void L3_로그인하지_않으면_세_주소_모두_401이다() {
        TestClient anonymous = newClient();

        assertError(anonymous.post(cancellations(1) + "/preview", previewBody(List.of(line(1, 1)))), 401, "LOGIN_REQUIRED");
        assertError(anonymous.post(cancellations(1), changedMind(1, 1)), 401, "LOGIN_REQUIRED");
        assertError(anonymous.post(cancellations(1) + "/1/withdraw", null), 401, "LOGIN_REQUIRED");
    }
}
