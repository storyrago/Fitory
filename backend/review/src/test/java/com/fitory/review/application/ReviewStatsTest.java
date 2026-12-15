package com.fitory.review.application;

import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.application.event.OrderCancellationCompletedEvent;
import com.fitory.review.application.event.OrderEventHandler;
import com.fitory.review.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ReviewStatsTest extends IntegrationTest {

    private static final String TEXT = "생각보다 두껍고 따뜻해서 좋아요";

    private record Stats(int count, long sum, long version) {}

    @Autowired
    OrderEventHandler orderEvents;

    private final JsonMapper mapper = new JsonMapper();

    @BeforeEach
    void names() {
        members.put(3, "김철수");
        members.put(4, "이영희");
    }

    private Stats stats() {
        return jdbc.sql("SELECT review_count, rating_sum, version FROM product_review_stats WHERE product_id = 5")
                .query((rs, n) -> new Stats(rs.getInt("review_count"), rs.getLong("rating_sum"), rs.getLong("version")))
                .optional().orElse(null);
    }

    private List<JsonNode> statsEvents() {
        return jdbc.sql("""
                        SELECT payload::text FROM review_outbox
                        WHERE type = 'REVIEW_STATS_CHANGED' ORDER BY created_at""")
                .query(String.class).list().stream().map(mapper::readTree).toList();
    }

    private long line(long memberId) {
        long line = nextId();
        insertEligibility(jdbc, memberId, 7, line, 1);
        return line;
    }

    private long write(long memberId, long line, int rating) {
        return clientFor(memberId).post("/api/reviews", Map.of("orderLineId", line, "rating", rating, "content", TEXT))
                .body().get("id").asLong();
    }

    @Test
    void 후기를_쓰고_고치고_지우면_합계와_버전이_바뀌고_그때마다_이벤트를_하나씩_넣는다() {
        long id = write(3, line(3), 5);
        assertThat(stats()).isEqualTo(new Stats(1, 5, 1));

        clientFor(3).put("/api/reviews/" + id, Map.of("rating", 3, "content", TEXT));
        assertThat(stats()).isEqualTo(new Stats(1, 3, 2));

        assertThat(clientFor(3).delete("/api/reviews/" + id, null).status()).isEqualTo(204);
        assertThat(stats()).isEqualTo(new Stats(0, 0, 3));

        List<JsonNode> events = statsEvents();
        assertThat(events).hasSize(3);
        JsonNode last = events.get(2);
        assertThat(last.get("type").asString()).isEqualTo("REVIEW_STATS_CHANGED");
        assertThat(last.get("productId").asLong()).isEqualTo(5);
        assertThat(last.get("reviewCount").asInt()).isZero();
        assertThat(last.get("ratingSum").asLong()).isZero();
        assertThat(last.get("version").asLong()).isEqualTo(3);
        assertThat(last.get("eventId").asString()).isNotBlank();
        assertThat(last.get("occurredAt").asString()).isNotBlank();
        assertThat(jdbc.sql("SELECT DISTINCT aggregate_id FROM review_outbox WHERE type = 'REVIEW_STATS_CHANGED'")
                .query(Long.class).list()).containsExactly(5L);
    }

    @Test
    void 별점이_그대로인_수정은_합계와_이벤트를_바꾸지_않는다() {
        long id = write(3, line(3), 4);

        clientFor(3).put("/api/reviews/" + id, Map.of("rating", 4, "content", TEXT + " 다시 씁니다"));

        assertThat(stats()).isEqualTo(new Stats(1, 4, 1));
        assertThat(statsEvents()).hasSize(1);
    }

    @Test
    void 숨긴_후기는_합계에서_빼고_숨긴_후기를_지워도_다시_빼지_않는다() {
        long line = line(3);
        long id = write(3, line, 5);

        orderEvents.handle(new OrderCancellationCompletedEvent(UUID.randomUUID(), 7, 3, 1,
                List.of(new OrderCancellationCompletedEvent.Line(line, 1))));
        assertThat(stats()).isEqualTo(new Stats(0, 0, 2));

        clientFor(3).delete("/api/reviews/" + id, null);
        assertThat(stats()).isEqualTo(new Stats(0, 0, 2));
        assertThat(statsEvents()).hasSize(2);
    }

    @Test
    void 같은_상품에_동시에_쓴_후기_두_개가_모두_반영된다() {
        long first = line(3);
        long second = line(4);

        CompletableFuture<Long> a = CompletableFuture.supplyAsync(() -> write(3, first, 5));
        CompletableFuture<Long> b = CompletableFuture.supplyAsync(() -> write(4, second, 4));
        CompletableFuture.allOf(a, b).join();

        assertThat(stats()).isEqualTo(new Stats(2, 9, 2));
        assertThat(statsEvents()).extracting(e -> e.get("version").asLong()).containsExactlyInAnyOrder(1L, 2L);
    }
}
