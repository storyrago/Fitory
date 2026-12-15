package com.fitory.review.infra.kafka;

import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.review.support.IntegrationTest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.ConsumerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class OutboxPublisherTest extends IntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(30);

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    @Autowired
    OutboxCleaner cleaner;

    private ConsumerRecord<String, String> awaitReviewEvent(String key) {
        try (Consumer<String, String> consumer = consumerFactory.createConsumer("test-review-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of(KafkaTopics.REVIEW_EVENTS));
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
    void 핏을_고른_후기는_review_events로_나가고_발행_시각이_찍힌다() {
        long line = nextId();
        insertEligibility(jdbc, 3, 7, line, 1);

        clientFor(3).post("/api/reviews", Map.of("orderLineId", line, "rating", 5,
                "content", "핏이 딱 맞아서 좋아요 추천합니다", "fit", "GOOD"));

        ConsumerRecord<String, String> record = awaitReviewEvent(Long.toString(line));
        JsonNode payload = new JsonMapper().readTree(record.value());
        assertThat(payload.get("type").asString()).isEqualTo("REVIEW_FIT_MARKED");
        assertThat(payload.get("orderLineId").asLong()).isEqualTo(line);
        assertThat(payload.get("memberId").asLong()).isEqualTo(3);
        assertThat(payload.get("fit").asString()).isEqualTo("GOOD");
        await().atMost(WAIT).until(() -> jdbc.sql(
                        "SELECT count(*) FROM review_outbox WHERE type = 'REVIEW_FIT_MARKED' AND published_at IS NOT NULL")
                .query(Long.class).single() == 1);
    }

    @Test
    void 보관_기간이_지난_발행_행만_지운다() {
        jdbc.sql("""
                INSERT INTO review_outbox (id, aggregate_id, type, payload, created_at, published_at) VALUES
                  (gen_random_uuid(), 1, 'REVIEW_FIT_MARKED', '{}', now() - interval '9 days', now() - interval '8 days'),
                  (gen_random_uuid(), 2, 'REVIEW_FIT_MARKED', '{}', now() - interval '2 days', now() - interval '1 day')""")
                .update();

        assertThat(cleaner.deletePublished()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT aggregate_id FROM review_outbox").query(Long.class).list()).containsExactly(2L);
    }
}
