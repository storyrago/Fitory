package com.fitory.order.infra.temporal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderLine;
import com.fitory.order.domain.ShippingAddress;
import com.fitory.order.domain.ShippingFeePolicy;
import com.fitory.order.infra.SagaProperties;
import io.temporal.client.WorkflowClient;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Temporal에 닿지 않으면 SDK가 오래 재시도하지 않고 시작 시간 제한 안에 실패해야 한다. 주문은 재시작 스케줄러가 나중에 시작한다. */
class TemporalOrderWorkflowStarterTimeoutTest {

    private final WorkflowServiceStubs unreachable = WorkflowServiceStubs.newServiceStubs(
            WorkflowServiceStubsOptions.newBuilder().setTarget("127.0.0.1:1").build());

    @AfterEach
    void tearDown() {
        unreachable.shutdownNow();
    }

    private static Order order() {
        Order order = Order.place(UUID.randomUUID(), 1,
                List.of(new OrderLine(11, 101, "브랜드A", "셔츠", "M", "/images/products/11.svg", 15000, 1)),
                new ShippingFeePolicy(50000, 3000),
                new ShippingAddress("홍길동", "01012345678", "04524", "서울시 중구 세종대로 1", "101호"),
                false, Instant.now());
        ReflectionTestUtils.setField(order, "id", 1L);
        return order;
    }

    @Test
    void Temporal에_닿지_않으면_시작_시간_제한_안에_실패한다() {
        TemporalOrderWorkflowStarter workflows = new TemporalOrderWorkflowStarter(
                WorkflowClient.newInstance(unreachable),
                new SagaProperties(Duration.ofSeconds(10), Duration.ofSeconds(15), Duration.ofMinutes(1),
                        Duration.ofSeconds(5), Duration.ofSeconds(1)));
        Order order = order();

        long startedAt = System.nanoTime();
        assertThatThrownBy(() -> workflows.start(order)).isInstanceOf(RuntimeException.class);

        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofSeconds(3));
    }
}
