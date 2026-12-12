package com.fitory.review.api;

import static com.fitory.review.support.ReviewTestData.cancelAll;
import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.insertReview;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.support.IntegrationTest;
import com.fitory.review.support.TestClient.Res;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class ReviewReadApiTest extends IntegrationTest {

    /** 회원 memberId의 주문 orderId에 줄을 만들고 후기를 넣는다. 만든 시각을 i초씩 늘려 순서를 정한다. */
    private long review(long memberId, long orderId, int secondsAgo, boolean hidden) {
        long line = nextId();
        insertEligibility(jdbc, memberId, orderId, line, 1);
        long id = insertReview(jdbc, memberId, line, "GOOD", hidden);
        jdbc.sql("UPDATE reviews SET created_at = now() - make_interval(secs => ?), updated_at = now() - make_interval(secs => ?) WHERE id = ?")
                .params(secondsAgo, secondsAgo, id).update();
        return id;
    }

    private static List<Long> ids(Res r) {
        List<Long> ids = new ArrayList<>();
        for (JsonNode item : r.body().get("items")) {
            ids.add(item.get("id").asLong());
        }
        return ids;
    }

    @Test
    void 상품_목록은_숨긴_후기를_빼고_최신순이며_로그인_없이_본다() {
        long old = review(3, 7, 30, false);
        long recent = review(4, 8, 10, false);
        review(5, 9, 5, true);

        Res r = newClient().get("/api/reviews?productId=5");

        assertThat(r.status()).isEqualTo(200);
        assertThat(ids(r)).containsExactly(recent, old);
        assertThat(r.body().get("totalCount").asLong()).isEqualTo(2);
        assertThat(r.body().get("totalPages").asInt()).isEqualTo(1);
        assertThat(r.body().get("page").asInt()).isEqualTo(1);
        JsonNode first = r.body().get("items").get(0);
        assertThat(first.get("authorName").asString()).isEqualTo("김*수");
        assertThat(first.get("sizeLabel").asString()).isEqualTo("L");
        assertThat(first.get("fit").asString()).isEqualTo("GOOD");
    }

    @Test
    void 상품_목록은_열_개씩_나눈다() {
        for (int i = 0; i < 12; i++) {
            review(3, 7, i, false);
        }

        Res page1 = newClient().get("/api/reviews?productId=5&page=1");
        Res page2 = newClient().get("/api/reviews?productId=5&page=2");

        assertThat(page1.body().get("items").size()).isEqualTo(10);
        assertThat(page2.body().get("items").size()).isEqualTo(2);
        assertThat(page2.body().get("totalCount").asLong()).isEqualTo(12);
        assertThat(page2.body().get("totalPages").asInt()).isEqualTo(2);
        assertThat(newClient().get("/api/reviews?productId=5&page=0").status()).isEqualTo(400);
        assertThat(newClient().get("/api/reviews?productId=999").body().get("totalCount").asLong()).isZero();
    }

    @Test
    void 내_후기는_숨긴_것도_나온다() {
        long visible = review(3, 7, 20, false);
        long hidden = review(3, 8, 10, true);
        review(4, 9, 5, false);

        Res r = clientFor(3).get("/api/reviews/me");

        assertThat(ids(r)).containsExactly(hidden, visible);
        assertThat(r.body().get("items").get(0).get("hidden").asBoolean()).isTrue();
        assertThat(r.body().get("items").get(0).get("productName").asString()).isEqualTo("반팔티");
    }

    @Test
    void 내_후기_하나는_내_것만_본다() {
        long id = review(3, 7, 0, true);

        assertThat(clientFor(3).get("/api/reviews/" + id).status()).isEqualTo(200);
        Res others = clientFor(4).get("/api/reviews/" + id);
        assertThat(others.status()).isEqualTo(404);
        assertThat(others.body().get("code").asString()).isEqualTo("REVIEW_NOT_FOUND");
    }

    @Test
    void 주문별_상태는_자격이_있는_내_줄만_준다() {
        long writable = nextId();
        long written = nextId();
        long cancelled = nextId();
        insertEligibility(jdbc, 3, 7, writable, 1);
        insertEligibility(jdbc, 3, 7, written, 2);
        insertEligibility(jdbc, 3, 7, cancelled, 1);
        long reviewId = insertReview(jdbc, 3, written, null, false);
        cancelAll(jdbc, cancelled);

        Res r = clientFor(3).get("/api/reviews/orders/7");

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().size()).isEqualTo(3);
        assertThat(r.body().get(0).get("orderLineId").asLong()).isEqualTo(writable);
        assertThat(r.body().get(0).get("status").asString()).isEqualTo("WRITABLE");
        assertThat(r.body().get(0).get("reviewId").isNull()).isTrue();
        assertThat(r.body().get(1).get("status").asString()).isEqualTo("WRITTEN");
        assertThat(r.body().get(1).get("reviewId").asLong()).isEqualTo(reviewId);
        assertThat(r.body().get(2).get("status").asString()).isEqualTo("CANCELLED");
        assertThat(clientFor(4).get("/api/reviews/orders/7").body().size()).isZero();
    }
}
