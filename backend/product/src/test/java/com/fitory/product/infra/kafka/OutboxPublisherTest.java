package com.fitory.product.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.product.support.IntegrationTest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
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

    @Test
    void 찜_이벤트는_wishlist_events로_나가고_발행_시각이_찍힌다() {
        long p = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39000, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        // 토픽을 비우지 않으므로 다른 테스트의 같은 번호 상품과 구분하려고 회원 번호를 새로 만든다
        long memberId = System.nanoTime() % 1_000_000_000L;

        clientFor(memberId).put("/api/products/" + p + "/wish");

        try (Consumer<String, String> consumer = consumerFactory.createConsumer("test-wish-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of(KafkaTopics.WISHLIST_EVENTS));
            List<JsonNode> found = new ArrayList<>();
            JsonMapper mapper = new JsonMapper();
            await().atMost(WAIT).pollInSameThread().until(() -> {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                    JsonNode value = mapper.readTree(r.value());
                    if (Long.toString(p).equals(r.key()) && value.get("memberId").asLong() == memberId) {
                        found.add(value);
                    }
                }
                return !found.isEmpty();
            });
            assertThat(found.getFirst().get("type").asString()).isEqualTo("WISH_ADDED");
        }
        await().atMost(WAIT).until(() -> jdbc.sql("SELECT count(*) FROM product_outbox WHERE published_at IS NOT NULL")
                .query(Long.class).single() == 1);
    }

    @Test
    void 보관_기간이_지난_발행_행만_지운다() {
        jdbc.sql("""
                INSERT INTO product_outbox (id, aggregate_id, type, payload, created_at, published_at) VALUES
                  (gen_random_uuid(), 1, 'WISH_ADDED', '{}', now() - interval '9 days', now() - interval '8 days'),
                  (gen_random_uuid(), 2, 'WISH_ADDED', '{}', now() - interval '2 days', now() - interval '1 day'),
                  (gen_random_uuid(), 3, 'WISH_ADDED', '{}', now() - interval '9 days', NULL)""")
                .update();

        assertThat(cleaner.deletePublished()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT aggregate_id FROM product_outbox ORDER BY aggregate_id").query(Long.class).list())
                .containsExactly(2L, 3L);
    }
}
