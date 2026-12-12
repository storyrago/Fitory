package com.fitory.review.infra.kafka;

import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.review.support.FakeProductClient;
import com.fitory.review.support.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;

@ExtendWith(OutputCaptureExtension.class)
class OrderEventConsumerTest extends IntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(30);

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    private static String confirmedJson(UUID eventId, long orderId, long orderLineId, long variantId) {
        return """
                {"eventId":"%s","type":"ORDER_CONFIRMED","orderId":%d,"memberId":3,\
                "confirmedAt":"2026-12-11T10:00:00Z","lines":[{"orderLineId":%d,"variantId":%d,"quantity":1}]}"""
                .formatted(eventId, orderId, orderLineId, variantId);
    }

    private static String cancelledJson(UUID eventId, long orderId, long orderLineId) {
        return """
                {"eventId":"%s","type":"ORDER_CANCELLATION_COMPLETED","orderId":%d,"memberId":3,\
                "cancellationId":1,"lines":[{"orderLineId":%d,"cancelledQuantity":1}]}"""
                .formatted(eventId, orderId, orderLineId);
    }

    private void send(long orderId, String json) throws Exception {
        kafka.send(KafkaTopics.ORDER_EVENTS, Long.toString(orderId), json).get(10, TimeUnit.SECONDS);
    }

    private long processedCount(UUID eventId) {
        return jdbc.sql("SELECT count(*) FROM processed_events WHERE event_id = ?").param(eventId)
                .query(Long.class).single();
    }

    private long eligibilityCount(long orderLineId) {
        return jdbc.sql("SELECT count(*) FROM review_eligibilities WHERE order_line_id = ?").param(orderLineId)
                .query(Long.class).single();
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

    private static boolean deadLetterErrorLogged(CapturedOutput output, long orderId) {
        return Pattern.compile("(?m)^.*ERROR.*DeadLetterLogger.*DLT로 보냈습니다.*키 " + orderId + ",.*$")
                .matcher(output.getAll()).find();
    }

    @Test
    void 확정_이벤트가_오면_자격이_생긴다() throws Exception {
        products.put(45, FakeProductClient.tee());
        long orderId = nextId();
        long line = nextId();
        UUID eventId = UUID.randomUUID();

        send(orderId, confirmedJson(eventId, orderId, line, 45));

        await().atMost(WAIT).until(() -> processedCount(eventId) == 1);
        assertThat(eligibilityCount(line)).isEqualTo(1);
    }

    @Test
    void product가_응답하지_않다가_살아나면_처리된다() throws Exception {
        products.down(true);
        long orderId = nextId();
        long line = nextId();
        UUID eventId = UUID.randomUUID();

        send(orderId, confirmedJson(eventId, orderId, line, 45));
        // 일반 재시도 한도(처음 1번 + 10번 = 11번)를 넘겨도 계속 다시 한다
        await().atMost(WAIT).until(() -> products.variantCalls() >= 13);
        assertThat(processedCount(eventId)).isZero();

        products.put(45, FakeProductClient.tee());
        products.down(false);

        await().atMost(WAIT).until(() -> processedCount(eventId) == 1);
        assertThat(eligibilityCount(line)).isEqualTo(1);
    }

    @Test
    void 자격이_없는_취소는_열_번_다시_한_뒤_DLT로_간다(CapturedOutput output) throws Exception {
        long orderId = nextId();
        UUID eventId = UUID.randomUUID();
        String json = cancelledJson(eventId, orderId, nextId());

        send(orderId, json);

        assertThat(awaitDeadLetter(Long.toString(orderId)).value()).isEqualTo(json);
        await().atMost(WAIT).until(() -> deadLetterErrorLogged(output, orderId));
        // 처음 1번 + 재시도 10번 = 실패 11번. 그 뒤로는 다시 하지 않는다
        assertThat(output.getAll()).containsPattern("주문 이벤트 처리 실패 11번째\\. 키 " + orderId + ":");
        assertThat(output.getAll()).doesNotContainPattern("주문 이벤트 처리 실패 12번째\\. 키 " + orderId + ":");
        assertThat(processedCount(eventId)).isZero();
    }

    @Test
    void 없는_variant의_확정_이벤트는_바로_DLT로_간다(CapturedOutput output) throws Exception {
        long orderId = nextId();
        String json = confirmedJson(UUID.randomUUID(), orderId, nextId(), 404_404);

        send(orderId, json);

        assertThat(awaitDeadLetter(Long.toString(orderId)).value()).isEqualTo(json);
        await().atMost(WAIT).until(() -> deadLetterErrorLogged(output, orderId));
        assertThat(products.variantCalls()).isEqualTo(1);
    }

    @Test
    void 깨진_JSON은_바로_DLT로_간다(CapturedOutput output) throws Exception {
        long orderId = nextId();

        send(orderId, "{깨진");

        assertThat(awaitDeadLetter(Long.toString(orderId)).value()).isEqualTo("{깨진");
        await().atMost(WAIT).until(() -> deadLetterErrorLogged(output, orderId));
    }

    @Test
    void DLT_로거는_다른_서비스가_보낸_메시지를_남기지_않는다(CapturedOutput output) throws Exception {
        long sizeKey = nextId();
        long reviewKey = nextId();
        ProducerRecord<String, String> fromSize =
                new ProducerRecord<>(KafkaTopics.ORDER_EVENTS_DLT, Long.toString(sizeKey), "{}");
        fromSize.headers().add(KafkaHeaders.DLT_ORIGINAL_CONSUMER_GROUP, "size-service".getBytes(StandardCharsets.UTF_8));
        ProducerRecord<String, String> fromReview =
                new ProducerRecord<>(KafkaTopics.ORDER_EVENTS_DLT, Long.toString(reviewKey), "{}");
        fromReview.headers().add(KafkaHeaders.DLT_ORIGINAL_CONSUMER_GROUP,
                KafkaTopics.CONSUMER_GROUP.getBytes(StandardCharsets.UTF_8));

        kafka.send(fromSize).get(10, TimeUnit.SECONDS);
        kafka.send(fromReview).get(10, TimeUnit.SECONDS);

        await().atMost(WAIT).until(() -> deadLetterErrorLogged(output, reviewKey));
        assertThat(deadLetterErrorLogged(output, sizeKey)).isFalse();
    }
}
