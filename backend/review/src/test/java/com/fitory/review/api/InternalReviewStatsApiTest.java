package com.fitory.review.api;

import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.insertReview;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.support.IntegrationTest;
import com.fitory.review.support.TestClient.Res;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class InternalReviewStatsApiTest extends IntegrationTest {

    private void review(long productId, int rating, boolean hidden) {
        long line = nextId();
        insertEligibility(jdbc, 3, nextId(), line, 1);
        long id = insertReview(jdbc, 3, line, null, hidden);
        jdbc.sql("UPDATE reviews SET rating = ?, product_id = ? WHERE id = ?").params(rating, productId, id).update();
    }

    @Test
    void 숨기지_않은_후기의_상품별_개수와_별점_합을_번호순으로_준다() {
        review(9, 3, false);
        review(5, 5, false);
        review(5, 4, false);
        review(5, 1, true);
        review(12, 2, true);

        Res r = newClient().get("/internal/reviews/stats");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body()).hasSize(2);
        JsonNode first = r.body().get(0);
        assertThat(first.get("productId").asLong()).isEqualTo(5);
        assertThat(first.get("count").asInt()).isEqualTo(2);
        assertThat(first.get("ratingSum").asLong()).isEqualTo(9);
        JsonNode second = r.body().get(1);
        assertThat(second.get("productId").asLong()).isEqualTo(9);
        assertThat(second.get("count").asInt()).isEqualTo(1);
        assertThat(second.get("ratingSum").asLong()).isEqualTo(3);
    }

    @Test
    void 후기가_없으면_빈_목록이다() {
        Res r = newClient().get("/internal/reviews/stats");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body()).isEmpty();
    }
}
