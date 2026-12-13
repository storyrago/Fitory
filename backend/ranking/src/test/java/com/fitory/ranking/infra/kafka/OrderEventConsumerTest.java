package com.fitory.ranking.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.ranking.support.IntegrationTest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;

class OrderEventConsumerTest extends IntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(30);

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    private static long seq = System.nanoTime() % 1_000_000_000L;

    private static long nextId() {
        return ++seq;
    }

    private static String confirmedJson(long orderId, long orderLineId, long variantId) {
        return """
                {"eventId":"%s","type":"ORDER_CONFIRMED","orderId":%d,"memberId":3,\
                "confirmedAt":"2026-12-14T01:00:00Z","lines":[{"orderLineId":%d,"variantId":%d,"quantity":2}]}"""
                .formatted(UUID.randomUUID(), orderId, orderLineId, variantId);
    }

    private static String cancelledJson(long orderId, long orderLineId) {
        return """
                {"eventId":"%s","type":"ORDER_CANCELLATION_COMPLETED","orderId":%d,"memberId":3,\
                "cancellationId":1,"lines":[{"orderLineId":%d,"cancelledQuantity":1}]}"""
                .formatted(UUID.randomUUID(), orderId, orderLineId);
    }

    private void send(long orderId, String json) throws Exception {
        kafka.send(KafkaTopics.ORDER_EVENTS, Long.toString(orderId), json).get(10, TimeUnit.SECONDS);
    }

    private Integer cancelledQuantity(long orderLineId) {
        return jdbc.sql("SELECT cancelled_quantity FROM member_purchases WHERE order_line_id = ?")
                .param(orderLineId).query(Integer.class).optional().orElse(null);
    }

    /** DLT를 처음부터 읽어 이 키의 메시지가 올 때까지 기다린다. */
    private ConsumerRecord<String, String> awaitDeadLetter(String key) {
        try (Consumer<String, String> consumer = consumerFactory.createConsumer("test-dlt-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of(KafkaTopics.ORDER_EVENTS_DLT));
            List<ConsumerRecord<String, String>> found = new ArrayList<>();
            await().atMost(WAIT).pollInSameThread().until(() -> {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                    if (key.equals(r.key())) {
                        found.add(r);
                    }
                }
                return !found.isEmpty();
            });
            return found.getFirst();
        }
    }

    @Test
    void 확정_뒤_취소를_받으면_구매와_취소_수량이_반영된다() throws Exception {
        long orderId = nextId();
        long line = nextId();
        products.variant(45, 75);

        send(orderId, confirmedJson(orderId, line, 45));
        send(orderId, cancelledJson(orderId, line));

        await().atMost(WAIT).untilAsserted(() -> assertThat(cancelledQuantity(line)).isEqualTo(1));
    }

    @Test
    void 구매_기록이_없는_취소는_재시도한_뒤_DLT로_간다() throws Exception {
        long orderId = nextId();

        send(orderId, cancelledJson(orderId, nextId()));

        assertThat(awaitDeadLetter(Long.toString(orderId)).value()).contains("ORDER_CANCELLATION_COMPLETED");
    }

    @Test
    void product가_모르는_variant는_바로_DLT로_간다() throws Exception {
        long orderId = nextId();

        send(orderId, confirmedJson(orderId, nextId(), 999));

        assertThat(awaitDeadLetter(Long.toString(orderId)).value()).contains("\"variantId\":999");
    }

    @Test
    void product가_응답하지_않으면_살아날_때까지_다시_한다() throws Exception {
        long orderId = nextId();
        long line = nextId();
        products.variant(45, 75);
        products.down(true);

        send(orderId, confirmedJson(orderId, line, 45));
        await().atMost(WAIT).until(() -> products.variantCalls() >= 3);
        assertThat(cancelledQuantity(line)).isNull();

        products.down(false);
        await().atMost(WAIT).untilAsserted(() -> assertThat(cancelledQuantity(line)).isZero());
    }
}
