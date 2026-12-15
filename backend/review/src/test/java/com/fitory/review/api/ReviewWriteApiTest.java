package com.fitory.review.api;

import static com.fitory.review.support.ReviewTestData.cancelAll;
import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.insertReview;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.support.IntegrationTest;
import com.fitory.review.support.TestClient.Res;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ReviewWriteApiTest extends IntegrationTest {

    private static final String TEXT = "생각보다 두껍고 따뜻해서 좋아요";
    private final JsonMapper mapper = new JsonMapper();

    private static Map<String, Object> body(long orderLineId, int rating, String content, String fit) {
        Map<String, Object> m = new HashMap<>();
        m.put("orderLineId", orderLineId);
        m.put("rating", rating);
        m.put("content", content);
        m.put("fit", fit);
        return m;
    }

    private static Map<String, Object> edit(int rating, String content, String fit) {
        Map<String, Object> m = new HashMap<>();
        m.put("rating", rating);
        m.put("content", content);
        m.put("fit", fit);
        return m;
    }

    private List<JsonNode> outboxPayloads() {
        return jdbc.sql("SELECT payload::text FROM review_outbox WHERE type = 'REVIEW_FIT_MARKED' ORDER BY created_at")
                .query(String.class).list()
                .stream().map(mapper::readTree).toList();
    }

    private long reviewCount() {
        return jdbc.sql("SELECT count(*) FROM reviews").query(Long.class).single();
    }

    private long line(long memberId, int quantity) {
        long line = nextId();
        insertEligibility(jdbc, memberId, 7, line, quantity);
        return line;
    }

    @Test
    void 확정된_줄에_후기를_쓰면_201이고_이름을_가린다() {
        long line = line(3, 1);
        members.put(3, "김철수");

        Res r = clientFor(3).post("/api/reviews", body(line, 5, "  " + TEXT + "  ", "GOOD"));

        assertThat(r.status()).isEqualTo(201);
        JsonNode b = r.body();
        assertThat(b.get("orderId").asLong()).isEqualTo(7);
        assertThat(b.get("orderLineId").asLong()).isEqualTo(line);
        assertThat(b.get("productId").asLong()).isEqualTo(5);
        assertThat(b.get("brandName").asString()).isEqualTo("브랜드A");
        assertThat(b.get("productName").asString()).isEqualTo("반팔티");
        assertThat(b.get("sizeLabel").asString()).isEqualTo("L");
        assertThat(b.get("rating").asInt()).isEqualTo(5);
        assertThat(b.get("content").asString()).isEqualTo(TEXT);
        assertThat(b.get("fit").asString()).isEqualTo("GOOD");
        assertThat(b.get("authorName").asString()).isEqualTo("김*수");
        assertThat(b.get("photos").size()).isZero();
        assertThat(b.get("edited").asBoolean()).isFalse();
        assertThat(b.get("hidden").asBoolean()).isFalse();
    }

    @Test
    void 핏을_고르면_같은_트랜잭션에서_핏_이벤트를_기록한다() {
        long line = line(3, 1);

        long id = clientFor(3).post("/api/reviews", body(line, 5, TEXT, "GOOD")).body().get("id").asLong();

        List<JsonNode> events = outboxPayloads();
        assertThat(events).hasSize(1);
        JsonNode e = events.getFirst();
        assertThat(e.get("type").asString()).isEqualTo("REVIEW_FIT_MARKED");
        assertThat(e.get("orderLineId").asLong()).isEqualTo(line);
        assertThat(e.get("memberId").asLong()).isEqualTo(3);
        assertThat(e.get("fit").asString()).isEqualTo("GOOD");
        assertThat(e.get("eventId").asString()).isNotBlank();
        Instant updatedAt = jdbc.sql("SELECT updated_at FROM reviews WHERE id = ?").param(id)
                .query(Timestamp.class).single().toInstant();
        assertThat(Instant.parse(e.get("markedAt").asString())).isEqualTo(updatedAt);
        assertThat(jdbc.sql("SELECT aggregate_id FROM review_outbox WHERE type = 'REVIEW_FIT_MARKED'")
                .query(Long.class).single()).isEqualTo(line);
    }

    @Test
    void 핏_없이_쓰면_이벤트가_없다() {
        Res r = clientFor(3).post("/api/reviews", body(line(3, 1), 4, TEXT, null));

        assertThat(r.status()).isEqualTo(201);
        assertThat(r.body().get("fit").isNull()).isTrue();
        assertThat(outboxPayloads()).isEmpty();
    }

    @Test
    void 자격이_없거나_남의_줄이면_404다() {
        long others = line(4, 1);

        Res none = clientFor(3).post("/api/reviews", body(nextId(), 5, TEXT, null));
        Res notMine = clientFor(3).post("/api/reviews", body(others, 5, TEXT, null));

        assertThat(none.status()).isEqualTo(404);
        assertThat(none.body().get("code").asString()).isEqualTo("ORDER_LINE_NOT_FOUND");
        assertThat(notMine.status()).isEqualTo(404);
    }

    @Test
    void 전부_취소된_줄은_409다() {
        long line = line(3, 1);
        cancelAll(jdbc, line);

        Res r = clientFor(3).post("/api/reviews", body(line, 5, TEXT, "GOOD"));

        assertThat(r.status()).isEqualTo(409);
        assertThat(r.body().get("code").asString()).isEqualTo("REVIEW_LINE_CANCELLED");
        assertThat(outboxPayloads()).isEmpty();
    }

    @Test
    void 같은_줄에_두_번_쓰면_409다() {
        long line = line(3, 1);
        clientFor(3).post("/api/reviews", body(line, 5, TEXT, null));

        Res r = clientFor(3).post("/api/reviews", body(line, 3, TEXT, null));

        assertThat(r.status()).isEqualTo(409);
        assertThat(r.body().get("code").asString()).isEqualTo("REVIEW_ALREADY_EXISTS");
    }

    @Test
    void 동시에_같은_줄에_두_번_쓰면_하나만_성공한다() {
        long line = line(3, 1);

        CompletableFuture<Res> a = CompletableFuture.supplyAsync(() -> clientFor(3).post("/api/reviews", body(line, 5, TEXT, "GOOD")));
        CompletableFuture<Res> b = CompletableFuture.supplyAsync(() -> clientFor(3).post("/api/reviews", body(line, 4, TEXT, "GOOD")));

        List<Integer> statuses = List.of(a.join().status(), b.join().status()).stream().sorted().toList();
        assertThat(statuses).containsExactly(201, 409);
        assertThat(reviewCount()).isEqualTo(1);
        assertThat(outboxPayloads()).hasSize(1);
    }

    @Test
    void 입력이_규칙에_맞지_않으면_400이다() {
        long line = line(3, 1);

        Res shortText = clientFor(3).post("/api/reviews", body(line, 5, "아홉 글자입니다요", null));
        Res longText = clientFor(3).post("/api/reviews", body(line, 5, "가".repeat(1001), null));
        Res rating = clientFor(3).post("/api/reviews", body(line, 6, TEXT, null));
        Res fit = clientFor(3).post("/api/reviews", body(line, 5, TEXT, "HUGE"));

        assertThat(shortText.status()).isEqualTo(400);
        assertThat(shortText.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("content");
        assertThat(longText.status()).isEqualTo(400);
        assertThat(rating.status()).isEqualTo(400);
        assertThat(rating.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("rating");
        assertThat(fit.status()).isEqualTo(400);
        assertThat(reviewCount()).isZero();
    }

    @Test
    void member가_응답하지_않으면_503이고_저장하지_않는다() {
        long line = line(3, 1);
        members.down(true);

        Res r = clientFor(3).post("/api/reviews", body(line, 5, TEXT, "GOOD"));

        assertThat(r.status()).isEqualTo(503);
        assertThat(r.body().get("code").asString()).isEqualTo("DEPENDENCY_UNAVAILABLE");
        assertThat(reviewCount()).isZero();
        assertThat(outboxPayloads()).isEmpty();
    }

    @Test
    void 핏이_바뀔_때만_이벤트를_더_기록한다() {
        long line = line(3, 1);
        long id = clientFor(3).post("/api/reviews", body(line, 5, TEXT, "GOOD")).body().get("id").asLong();

        Res same = clientFor(3).put("/api/reviews/" + id, edit(4, TEXT + " 수정", "GOOD"));
        assertThat(same.status()).isEqualTo(200);
        assertThat(same.body().get("edited").asBoolean()).isTrue();
        assertThat(same.body().get("rating").asInt()).isEqualTo(4);
        assertThat(outboxPayloads()).hasSize(1);

        clientFor(3).put("/api/reviews/" + id, edit(4, TEXT, "TIGHT"));
        assertThat(outboxPayloads()).hasSize(2);
        assertThat(outboxPayloads().get(1).get("fit").asString()).isEqualTo("TIGHT");

        Res cleared = clientFor(3).put("/api/reviews/" + id, edit(4, TEXT, null));
        assertThat(cleared.body().get("fit").isNull()).isTrue();
        assertThat(outboxPayloads()).hasSize(2);
    }

    @Test
    void 숨긴_후기는_고칠_수_없고_지울_수는_있다() {
        long line = line(3, 1);
        long id = insertReview(jdbc, 3, line, "GOOD", true);

        Res put = clientFor(3).put("/api/reviews/" + id, edit(5, TEXT, "LOOSE"));
        assertThat(put.status()).isEqualTo(409);
        assertThat(put.body().get("code").asString()).isEqualTo("REVIEW_HIDDEN");

        assertThat(clientFor(3).delete("/api/reviews/" + id, null).status()).isEqualTo(204);
        assertThat(reviewCount()).isZero();
    }

    @Test
    void 지운_뒤_같은_줄에_다시_쓸_수_있다() {
        long line = line(3, 1);
        long id = clientFor(3).post("/api/reviews", body(line, 5, TEXT, "GOOD")).body().get("id").asLong();

        assertThat(clientFor(3).delete("/api/reviews/" + id, null).status()).isEqualTo(204);

        assertThat(clientFor(3).post("/api/reviews", body(line, 2, TEXT, null)).status()).isEqualTo(201);
        // 지우기와 핏 비우기는 이벤트를 보내지 않는다
        assertThat(outboxPayloads()).hasSize(1);
    }

    @Test
    void 남의_후기는_고치거나_지울_수_없다() {
        long line = line(3, 1);
        long id = clientFor(3).post("/api/reviews", body(line, 5, TEXT, null)).body().get("id").asLong();

        assertThat(clientFor(4).put("/api/reviews/" + id, edit(1, TEXT, null)).status()).isEqualTo(404);
        assertThat(clientFor(4).delete("/api/reviews/" + id, null).status()).isEqualTo(404);
        assertThat(reviewCount()).isEqualTo(1);
    }
}
