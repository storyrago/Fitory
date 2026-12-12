package com.fitory.review.api;

import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.insertReview;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.support.IntegrationTest;
import com.fitory.review.support.TestClient.Res;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class ReviewSummaryApiTest extends IntegrationTest {

    /** 상품 5의 후기를 넣는다(ReviewTestData는 상품 5로 넣는다). */
    private void review(int rating, String fit, boolean hidden) {
        long line = nextId();
        insertEligibility(jdbc, 3, nextId(), line, 1);
        long id = insertReview(jdbc, 3, line, fit, hidden);
        jdbc.sql("UPDATE reviews SET rating = ? WHERE id = ?").params(rating, id).update();
    }

    @Test
    void 숨기지_않은_후기의_별점_평균과_핏_수를_로그인_없이_준다() {
        review(5, "GOOD", false);
        review(5, "GOOD", false);
        review(4, "LOOSE", false);
        review(3, null, false);
        review(1, "TIGHT", true);

        Res r = newClient().get("/api/reviews/summary?productId=5");

        assertThat(r.status()).isEqualTo(200);
        JsonNode body = r.body();
        assertThat(body.get("count").asLong()).isEqualTo(4);
        // (5 + 5 + 4 + 3) / 4 = 4.25 → 소수 첫째 자리 반올림 4.3
        assertThat(body.get("averageRating").asDouble()).isEqualTo(4.3);
        JsonNode fit = body.get("fit");
        assertThat(fit.get("total").asLong()).isEqualTo(3);
        assertThat(fit.get("loose").asLong()).isEqualTo(1);
        assertThat(fit.get("good").asLong()).isEqualTo(2);
        assertThat(fit.get("tight").asLong()).isZero();
    }

    @Test
    void 후기가_없으면_0개이고_평균은_null이다() {
        JsonNode body = newClient().get("/api/reviews/summary?productId=999").body();

        assertThat(body.get("count").asLong()).isZero();
        assertThat(body.get("averageRating").isNull()).isTrue();
        assertThat(body.get("fit").get("total").asLong()).isZero();
    }

    @Test
    void 상품_번호가_없거나_숫자가_아니면_400이다() {
        assertThat(newClient().get("/api/reviews/summary").status()).isEqualTo(400);
        Res bad = newClient().get("/api/reviews/summary?productId=abc");
        assertThat(bad.status()).isEqualTo(400);
        assertThat(bad.body().get("code").asString()).isEqualTo("INVALID_INPUT");
    }
}
