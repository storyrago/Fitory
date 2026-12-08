package com.fitory.order.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.application.CancelCommand;
import com.fitory.order.application.CancelLineInput;
import com.fitory.order.application.CancellationService;
import com.fitory.order.application.OrderService;
import com.fitory.order.domain.CancelReason;
import com.fitory.order.domain.OutboxEventRepository;
import com.fitory.order.infra.OutboxProperties;
import com.fitory.order.support.IntegrationTest;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 설계서 4.3. 오래된 순서로 보내고, 브로커가 받았을 때만 published_at을 채운다. */
class OutboxPublisherTest extends IntegrationTest {

    private final JsonMapper mapper = new JsonMapper();

    @Autowired
    OutboxPublisher publisher;

    @Autowired
    OutboxEventRepository outbox;

    @Autowired
    OutboxProperties props;

    @Autowired
    TransactionTemplate tx;

    @Autowired
    Clock clock;

    @Autowired
    KafkaContainer kafka;

    @Autowired
    OrderService orderService;

    @Autowired
    CancellationService cancellationService;

    private List<UUID> eventIds() {
        return jdbc.sql("SELECT id FROM order_outbox ORDER BY created_at").query(UUID.class).list();
    }

    private List<Object> publishedAts() {
        return jdbc.sql("SELECT published_at FROM order_outbox ORDER BY created_at")
                .query((rs, i) -> rs.getObject("published_at")).list();
    }

    private JsonNode json(String text) {
        return mapper.readTree(text);
    }

    private long confirmedOrder() {
        long orderId = insertOrder(1, "PROCESSING", false, true, Instant.now(), 101);
        orderService.markConfirmed(orderId);
        return orderId;
    }

    /** 확정 이벤트 뒤에 줄 전체 취소 완료 이벤트까지 남긴다. */
    private long confirmedThenCancelledOrder() {
        long orderId = confirmedOrder();
        long lineId = lineIds(orderId).getFirst();
        long cancellationId = cancellationService.request(1, orderId, new CancelCommand(
                List.of(new CancelLineInput(lineId, 1)), CancelReason.CHANGED_MIND, null)).getId();
        jdbc.sql("UPDATE order_cancellations SET status = 'APPROVED', decided_at = now() WHERE id = ?")
                .param(cancellationId).update();
        cancellationService.markCompleted(cancellationId);
        return orderId;
    }

    @Test
    void P1_보내고_브로커가_받으면_published_at을_채운다() {
        long orderId = confirmedOrder();
        UUID eventId = eventIds().getFirst();

        int sent = publisher.publishPending();

        assertThat(sent).isEqualTo(1);
        assertThat(publishedAts()).allMatch(at -> at != null);
        List<ConsumerRecord<String, String>> records = KafkaTestConsumer.read(kafka.getBootstrapServers(),
                "order-events", r -> r.value().contains(eventId.toString()), 1);
        assertThat(records).hasSize(1);
        ConsumerRecord<String, String> record = records.getFirst();
        assertThat(record.key()).isEqualTo(String.valueOf(orderId));
        JsonNode value = json(record.value());
        assertThat(value.get("eventId").asString()).isEqualTo(eventId.toString());
        assertThat(value.get("type").asString()).isEqualTo("ORDER_CONFIRMED");
        assertThat(value.get("orderId").asLong()).isEqualTo(orderId);
    }

    @Test
    void P2_이미_보낸_이벤트는_다시_보내지_않는다() {
        confirmedOrder();
        UUID eventId = eventIds().getFirst();
        publisher.publishPending();

        int sent = publisher.publishPending();

        assertThat(sent).isZero();
        assertThat(KafkaTestConsumer.readAll(kafka.getBootstrapServers(), "order-events",
                r -> r.value().contains(eventId.toString()))).hasSize(1);
    }

    @Test
    void P3_같은_주문의_이벤트는_같은_파티션에_만든_순서대로_들어간다() {
        long orderId = confirmedThenCancelledOrder();
        List<UUID> ids = eventIds();
        assertThat(ids).hasSize(2);

        int sent = publisher.publishPending();

        assertThat(sent).isEqualTo(2);
        List<ConsumerRecord<String, String>> records = KafkaTestConsumer.read(kafka.getBootstrapServers(),
                "order-events", r -> ids.stream().anyMatch(id -> r.value().contains(id.toString())), 2);
        assertThat(records).hasSize(2);
        assertThat(records).extracting(ConsumerRecord::key).containsOnly(String.valueOf(orderId));
        assertThat(records.get(0).partition()).isEqualTo(records.get(1).partition());
        assertThat(records).extracting(r -> json(r.value()).get("type").asString())
                .containsExactly("ORDER_CONFIRMED", "ORDER_CANCELLATION_COMPLETED");
    }

    @Test
    void P4_브로커에_보내지_못하면_published_at을_비워_두고_다음_주기에_다시_보낸다() {
        confirmedThenCancelledOrder();
        Map<String, Object> config = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:1",
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.MAX_BLOCK_MS_CONFIG, 500);
        DefaultKafkaProducerFactory<String, String> factory = new DefaultKafkaProducerFactory<>(config);
        try {
            OutboxPublisher broken = new OutboxPublisher(outbox, new KafkaTemplate<>(factory), tx, props, clock);

            assertThat(broken.publishPending()).isZero();
            assertThat(publishedAts()).containsOnlyNulls();
        } finally {
            factory.destroy();
        }

        assertThat(publisher.publishPending()).isEqualTo(2);
        assertThat(publishedAts()).allMatch(at -> at != null);
    }
}
