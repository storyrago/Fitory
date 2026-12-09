package com.fitory.order.api;

import static com.fitory.order.api.OrderRequests.assertError;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient;
import com.fitory.order.support.TestClient.Res;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class AdminCancellationApiTest extends IntegrationTest {

    private static final String ADMIN = "/api/admin/cancellations";

    private TestClient admin;
    private TestClient member1;

    @BeforeEach
    void setUp() {
        admin = adminClient();
        member1 = clientFor(1);
    }

    private static String cancellations(long orderId) {
        return "/api/orders/" + orderId + "/cancellations";
    }

    private static Map<String, Object> changedMind(long orderLineId, int quantity) {
        return Map.of("lines", List.of(Map.of("orderLineId", orderLineId, "quantity", quantity)),
                "reasonCode", "CHANGED_MIND");
    }

    private static Map<String, Object> reject(String reason) {
        return Map.of("reason", reason);
    }

    /** 회원 1의 30,000원 × 2개 주문을 만들고 1개를 신청한다. 취소 번호. */
    private long requested() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
        return request(orderId, lineIds(orderId).getFirst(), 1);
    }

    private long request(long orderId, long lineId, int quantity) {
        Res r = member1.post(cancellations(orderId), changedMind(lineId, quantity));
        assertThat(r.status()).isEqualTo(201);
        return r.body().get("id").asLong();
    }

    private long orderOf(long cancellationId) {
        return jdbc.sql("SELECT order_id FROM order_cancellations WHERE id = ?").param(cancellationId)
                .query(Long.class).single();
    }

    private String withdrawPath(long cancellationId) {
        return cancellations(orderOf(cancellationId)) + "/" + cancellationId + "/withdraw";
    }

    private int cancelRequested(long orderId) {
        return jdbc.sql("SELECT cancel_requested_quantity FROM order_lines WHERE order_id = ?")
                .param(orderId).query(Integer.class).single();
    }

    private String status(long cancellationId) {
        return jdbc.sql("SELECT status FROM order_cancellations WHERE id = ?").param(cancellationId)
                .query(String.class).single();
    }

    private boolean workflowStarted(long cancellationId) {
        return jdbc.sql("SELECT workflow_started FROM order_cancellations WHERE id = ?").param(cancellationId)
                .query(Boolean.class).single();
    }

    @Test
    void C9_거절하면_사유를_남기고_잡아_둔_수량을_풀어_다시_신청할_수_있다() {
        long id = requested();
        long orderId = orderOf(id);

        Res r = admin.post(ADMIN + "/" + id + "/reject", reject("이미 출고 준비 중입니다"));

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("id").asLong()).isEqualTo(id);
        assertThat(r.body().get("status").asString()).isEqualTo("REJECTED");
        assertThat(r.body().get("rejectReason").asString()).isEqualTo("이미 출고 준비 중입니다");
        assertThat(r.body().get("decidedAt").asString()).isNotBlank();
        assertThat(cancelRequested(orderId)).isZero();
        JsonNode c = member1.get("/api/orders/" + orderId).body().get("cancellations").get(0);
        assertThat(c.get("status").asString()).isEqualTo("REJECTED");
        assertThat(c.get("rejectReason").asString()).isEqualTo("이미 출고 준비 중입니다");
        assertThat(member1.post(cancellations(orderId), changedMind(lineIds(orderId).getFirst(), 2)).status())
                .isEqualTo(201);
        assertThat(cancellationStarter.started()).isEmpty();
    }

    @Test
    void C9b_거절_사유가_비었거나_200자를_넘으면_400이다() {
        long id = requested();

        assertError(admin.post(ADMIN + "/" + id + "/reject", reject("")), 400, "INVALID_INPUT");
        assertError(admin.post(ADMIN + "/" + id + "/reject", reject("   ")), 400, "INVALID_INPUT");
        assertError(admin.post(ADMIN + "/" + id + "/reject", reject("가".repeat(201))), 400, "INVALID_INPUT");
        assertThat(status(id)).isEqualTo("REQUESTED");
    }

    @Test
    void C10_승인과_철회가_동시에_오면_하나만_성공한다() throws Exception {
        long id = requested();
        String withdraw = withdrawPath(id);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Function<Boolean, java.util.concurrent.Callable<Res>> task = approve -> () -> {
            TestClient c = approve ? adminClient() : clientFor(1);
            ready.countDown();
            go.await();
            return approve ? c.post(ADMIN + "/" + id + "/approve", null) : c.post(withdraw, null);
        };
        Res approved;
        Res withdrawn;
        try {
            Future<Res> a = pool.submit(task.apply(true));
            Future<Res> w = pool.submit(task.apply(false));
            ready.await();
            go.countDown();
            approved = a.get();
            withdrawn = w.get();
        } finally {
            pool.shutdownNow();
        }

        assertThat(List.of(approved.status(), withdrawn.status())).containsExactlyInAnyOrder(200, 409);
        Res loser = approved.status() == 409 ? approved : withdrawn;
        assertThat(loser.body().get("code").asString()).isEqualTo("CANCELLATION_ALREADY_DECIDED");
        assertThat(status(id)).isEqualTo(approved.status() == 200 ? "APPROVED" : "WITHDRAWN");
        assertThat(cancelRequested(orderOf(id))).isEqualTo(approved.status() == 200 ? 1 : 0);
    }

    @Test
    void C11_이미_결정된_취소는_승인_거절_철회_모두_409이다() {
        long approvedId = requested();
        assertThat(admin.post(ADMIN + "/" + approvedId + "/approve", null).status()).isEqualTo(200);
        long rejectedId = requested();
        assertThat(admin.post(ADMIN + "/" + rejectedId + "/reject", reject("사유")).status()).isEqualTo(200);
        long withdrawnId = requested();
        assertThat(member1.post(withdrawPath(withdrawnId), null).status()).isEqualTo(200);

        for (long id : new long[] {approvedId, rejectedId, withdrawnId}) {
            assertError(admin.post(ADMIN + "/" + id + "/approve", null), 409, "CANCELLATION_ALREADY_DECIDED");
            assertError(admin.post(ADMIN + "/" + id + "/reject", reject("사유")), 409, "CANCELLATION_ALREADY_DECIDED");
            assertError(member1.post(withdrawPath(id), null), 409, "CANCELLATION_ALREADY_DECIDED");
        }
        assertThat(status(approvedId)).isEqualTo("APPROVED");
        assertThat(status(rejectedId)).isEqualTo("REJECTED");
        assertThat(status(withdrawnId)).isEqualTo("WITHDRAWN");
        assertThat(cancellationStarter.started()).containsExactly(approvedId);
    }

    @Test
    void C13_관리자가_아니면_403이고_로그인하지_않으면_401이다() {
        long id = requested();
        TestClient anonymous = newClient();

        Res list = member1.get(ADMIN);
        assertError(list, 403, "FORBIDDEN");
        assertThat(list.body().get("message").asString()).isNotBlank();
        assertThat(list.body().get("fieldErrors").isArray()).isTrue();
        assertThat(list.body().get("fieldErrors").size()).isZero();
        assertError(member1.post(ADMIN + "/" + id + "/approve", null), 403, "FORBIDDEN");
        assertError(member1.post(ADMIN + "/" + id + "/reject", reject("사유")), 403, "FORBIDDEN");

        assertError(anonymous.get(ADMIN), 401, "LOGIN_REQUIRED");
        assertError(anonymous.post(ADMIN + "/" + id + "/approve", null), 401, "LOGIN_REQUIRED");
        assertError(anonymous.post(ADMIN + "/" + id + "/reject", reject("사유")), 401, "LOGIN_REQUIRED");
        assertThat(status(id)).isEqualTo("REQUESTED");
    }

    @Test
    void G1_승인하면_워크플로를_시작한다() {
        long id = requested();

        Res r = admin.post(ADMIN + "/" + id + "/approve", null);

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("id").asLong()).isEqualTo(id);
        assertThat(r.body().get("status").asString()).isEqualTo("APPROVED");
        assertThat(r.body().get("decidedAt").asString()).isNotBlank();
        assertThat(cancellationStarter.started()).containsExactly(id);
        assertThat(workflowStarted(id)).isTrue();
        assertThat(cancelRequested(orderOf(id))).isEqualTo(1);
    }

    @Test
    void G2_목록은_상태로_거르고_신청_오래된_순이다() {
        long first = requested();
        long orderB = insertConfirmedOrder(2, new LineSpec(102, 15000, 3), new LineSpec(103, 8000, 1));
        List<Long> linesB = lineIds(orderB);
        Res second = clientFor(2).post(cancellations(orderB), Map.of(
                "lines", List.of(Map.of("orderLineId", linesB.get(0), "quantity", 2),
                        Map.of("orderLineId", linesB.get(1), "quantity", 1)),
                "reasonCode", "OTHER", "reasonDetail", "주소 오류"));
        assertThat(second.status()).isEqualTo(201);
        long secondId = second.body().get("id").asLong();
        long approvedId = requested();
        assertThat(admin.post(ADMIN + "/" + approvedId + "/approve", null).status()).isEqualTo(200);

        Res r = admin.get(ADMIN + "?status=REQUESTED");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("totalCount").asLong()).isEqualTo(2);
        assertThat(r.body().get("totalPages").asInt()).isEqualTo(1);
        assertThat(r.body().get("page").asInt()).isEqualTo(1);
        JsonNode items = r.body().get("items");
        assertThat(items.size()).isEqualTo(2);
        JsonNode a = items.get(0);
        assertThat(a.get("id").asLong()).isEqualTo(first);
        assertThat(a.get("orderId").asLong()).isEqualTo(orderOf(first));
        assertThat(a.get("memberId").asLong()).isEqualTo(1);
        assertThat(a.get("status").asString()).isEqualTo("REQUESTED");
        assertThat(a.get("reasonCode").asString()).isEqualTo("CHANGED_MIND");
        assertThat(a.get("refundAmount").asInt()).isEqualTo(27000);
        assertThat(a.get("shippingFeeDeducted").asBoolean()).isTrue();
        assertThat(a.get("requestedAt").asString()).isNotBlank();
        JsonNode aLine = a.get("lines").get(0);
        assertThat(aLine.get("orderLineId").asLong()).isEqualTo(lineIds(orderOf(first)).getFirst());
        assertThat(aLine.get("productName").asString()).isEqualTo("상품101");
        assertThat(aLine.get("sizeLabel").asString()).isEqualTo("M");
        assertThat(aLine.get("unitPrice").asInt()).isEqualTo(30000);
        assertThat(aLine.get("quantity").asInt()).isEqualTo(1);
        JsonNode b = items.get(1);
        assertThat(b.get("id").asLong()).isEqualTo(secondId);
        assertThat(b.get("memberId").asLong()).isEqualTo(2);
        assertThat(b.get("reasonDetail").asString()).isEqualTo("주소 오류");
        assertThat(b.get("lines").size()).isEqualTo(2);
        assertThat(b.get("lines").get(0).get("productName").asString()).isEqualTo("상품102");
        assertThat(b.get("lines").get(0).get("unitPrice").asInt()).isEqualTo(15000);
        assertThat(b.get("lines").get(0).get("quantity").asInt()).isEqualTo(2);
        assertThat(b.get("lines").get(1).get("productName").asString()).isEqualTo("상품103");

        Res all = admin.get(ADMIN);
        assertThat(all.status()).isEqualTo(200);
        assertThat(all.body().get("totalCount").asLong()).isEqualTo(3);
        assertThat(all.body().get("items").size()).isEqualTo(3);

        Res wrongStatus = admin.get(ADMIN + "?status=NOPE");
        assertError(wrongStatus, 400, "INVALID_INPUT");
        assertThat(wrongStatus.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("status");
        Res wrongPage = admin.get(ADMIN + "?page=0");
        assertError(wrongPage, 400, "INVALID_INPUT");
        assertThat(wrongPage.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("page");
    }

    @Test
    void G3_없는_취소는_404이다() {
        assertError(admin.post(ADMIN + "/999/approve", null), 404, "CANCELLATION_NOT_FOUND");
        assertError(admin.post(ADMIN + "/999/reject", reject("사유")), 404, "CANCELLATION_NOT_FOUND");
    }
}
