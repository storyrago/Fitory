package com.fitory.product.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.product.support.IntegrationTest;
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

class ReviewEventConsumerTest extends IntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(30);

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    /** Kafka 토픽은 테스트 사이에 비우지 않으므로 상품 번호가 겹치지 않게 한다. */
    private static long seq = System.nanoTime() % 1_000_000_000L;

    private static long nextId() {
        return ++seq;
    }

    private void send(long productId, String json) throws Exception {
        kafka.send(KafkaTopics.REVIEW_EVENTS, Long.toString(productId), json).get(10, TimeUnit.SECONDS);
    }

    private static String statsJson(long productId, int count, int sum, long version) {
        return """
                {"eventId":"%s","type":"REVIEW_STATS_CHANGED","occurredAt":"2026-12-15T01:00:00Z",\
                "productId":%d,"reviewCount":%d,"ratingSum":%d,"version":%d}"""
                .formatted(UUID.randomUUID(), productId, count, sum, version);
    }

    private Integer reviewCount(long productId) {
        return jdbc.sql("SELECT review_count FROM product_review_stats WHERE product_id = ?")
                .param(productId).query(Integer.class).optional().orElse(null);
    }

    @Test
    void 합계_이벤트를_받으면_사본을_둔다() throws Exception {
        long productId = nextId();

        send(productId, statsJson(productId, 11, 46, 11));

        await().atMost(WAIT).until(() -> Integer.valueOf(11).equals(reviewCount(productId)));
    }

    @Test
    void 모르는_후기_이벤트는_넘기고_다음_이벤트를_처리한다() throws Exception {
        long productId = nextId();

        send(productId, """
                {"eventId":"%s","type":"REVIEW_FIT_MARKED","orderLineId":1,"memberId":3,"fit":"GOOD",\
                "markedAt":"2026-12-15T01:00:00Z"}""".formatted(UUID.randomUUID()));
        send(productId, statsJson(productId, 1, 5, 1));

        await().atMost(WAIT).until(() -> Integer.valueOf(1).equals(reviewCount(productId)));
    }

    @Test
    void 깨진_JSON은_바로_DLT로_보낸다() throws Exception {
        String key = Long.toString(nextId());
        kafka.send(KafkaTopics.REVIEW_EVENTS, key, "{not json").get(10, TimeUnit.SECONDS);

        try (Consumer<String, String> consumer = consumerFactory.createConsumer("test-dlt-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of(KafkaTopics.REVIEW_EVENTS_DLT));
            List<ConsumerRecord<String, String>> found = new ArrayList<>();
            await().atMost(WAIT).pollInSameThread().until(() -> {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                    if (key.equals(r.key())) {
                        found.add(r);
                    }
                }
                return !found.isEmpty();
            });
            assertThat(found.getFirst().value()).isEqualTo("{not json");
        }
    }
}
