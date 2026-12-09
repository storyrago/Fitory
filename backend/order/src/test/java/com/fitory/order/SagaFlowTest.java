package com.fitory.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.order.infra.temporal.TemporalOrderWorkflowStarter;
import com.fitory.order.support.IntegrationTest;
import com.fitory.order.support.TestClient;
import com.fitory.order.support.TestClient.Res;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

/** 주문 API부터 워크플로, 주문 상태 액티비티까지. product와 payment는 가짜 참여자가 맡는다. */
@TestPropertySource(properties = {
        "fitory.saga.stock-timeout=2s",
        "fitory.saga.payment-timeout=2s",
        "fitory.saga.max-retry-interval=1s"})
class SagaFlowTest extends IntegrationTest {

    @Autowired
    TemporalOrderWorkflowStarter temporal;

    private TestClient member1;

    @BeforeEach
    void setUp() {
        useFreshOrderIds();
        givenOrderFixtures();
        starter.delegateTo(temporal);
        member1 = clientFor(1);
        cartItem(1, 101);
        cartItem(1, 102);
        cartItem(1, 103);
    }

    /** 장바구니의 101, 102를 1개씩 주문한다. 20000 + 9000 + 배송비 3000. */
    private long placeFromCart() {
        Res r = member1.post("/api/orders", Map.of(
                "requestId", UUID.randomUUID().toString(),
                "items", List.of(Map.of("variantId", 101, "quantity", 1), Map.of("variantId", 102, "quantity", 1)),
                "addressId", 7,
                "expectedTotalAmount", 32000,
                "fromCart", true));
        assertThat(r.status()).isEqualTo(202);
        return r.body().get("orderId").asLong();
    }

    @Test
    void 주문하면_사가가_끝나_확정되고_주문한_옵션이_장바구니에서_빠진다() {
        long orderId = placeFromCart();

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(member1.get("/api/orders/" + orderId).body().get("status").asString())
                        .isEqualTo("CONFIRMED"));
        assertThat(cartVariants(1)).containsExactly(103L);
    }

    @Test
    void 결제가_거절되면_실패로_끝나고_재고를_되돌린다() {
        fakePayment.decline(true);

        long orderId = placeFromCart();

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            Res r = member1.get("/api/orders/" + orderId);
            assertThat(r.body().get("status").asString()).isEqualTo("FAILED");
            assertThat(r.body().get("failureReason").asString()).isEqualTo("PAYMENT_DECLINED");
            assertThat(fakeStock.restored()).containsExactly(orderId);
        });
        assertThat(cartVariants(1)).containsExactly(101L, 102L, 103L);
    }
}
