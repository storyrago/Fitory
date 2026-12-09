package com.fitory.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.order.infra.temporal.TemporalCancellationWorkflowStarter;
import com.fitory.order.saga.RefundPaymentCommand;
import com.fitory.order.saga.RestoreStockForCancellationCommand;
import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient;
import com.fitory.order.support.TestClient.Res;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

/** 취소 신청 API부터 관리자 승인, 취소 워크플로, 완료 액티비티까지. product와 payment는 가짜 참여자가 맡는다. */
@TestPropertySource(properties = "fitory.saga.max-retry-interval=1s")
class CancelFlowTest extends IntegrationTest {

    @Autowired
    TemporalCancellationWorkflowStarter temporal;

    private TestClient member1;

    @BeforeEach
    void setUp() {
        useFreshOrderIds();
        useFreshCancellationIds();
        cancellationStarter.delegateTo(temporal);
        member1 = clientFor(1);
    }

    @Test
    void 승인하면_환불하고_재고를_되돌린_뒤_취소를_완료한다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 2));
        long lineId = lineIds(orderId).getFirst();
        Res requested = member1.post("/api/orders/" + orderId + "/cancellations", Map.of(
                "lines", List.of(Map.of("orderLineId", lineId, "quantity", 1)), "reasonCode", "CHANGED_MIND"));
        assertThat(requested.status()).isEqualTo(201);
        long id = requested.body().get("id").asLong();

        assertThat(adminClient().post("/api/admin/cancellations/" + id + "/approve", null).status()).isEqualTo(200);

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            JsonNode detail = member1.get("/api/orders/" + orderId).body();
            assertThat(detail.get("cancellations").get(0).get("status").asString()).isEqualTo("COMPLETED");
            assertThat(detail.get("lines").get(0).get("cancelledQuantity").asInt()).isEqualTo(1);
            assertThat(detail.get("lines").get(0).get("cancelRequestedQuantity").asInt()).isZero();
            assertThat(detail.get("status").asString()).isEqualTo("CONFIRMED");
        });
        assertThat(fakePayment.refunded()).containsExactly(new RefundPaymentCommand(id, orderId, 27000));
        assertThat(fakeStock.restoredForCancellation()).containsExactly(new RestoreStockForCancellationCommand(
                id, orderId, List.of(new RestoreStockForCancellationCommand.Line(101, 1))));
    }
}
