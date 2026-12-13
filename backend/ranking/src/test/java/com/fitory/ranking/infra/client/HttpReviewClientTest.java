package com.fitory.ranking.infra.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.ranking.application.review.ReviewStatsRow;
import com.fitory.ranking.application.review.ReviewUnavailableException;
import com.fitory.ranking.support.FakeHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpReviewClientTest {

    private final FakeHttpServer review = new FakeHttpServer();

    @AfterEach
    void tearDown() {
        review.close();
    }

    private HttpReviewClient clientAt(String baseUrl) {
        return new HttpReviewClient(FakeHttpServer.internalClient(baseUrl));
    }

    @Test
    void 후기_통계를_읽는다() {
        review.respond(200, "[{\"productId\": 5, \"count\": 2, \"ratingSum\": 9}]");

        assertThat(clientAt(review.baseUrl()).stats()).containsExactly(new ReviewStatsRow(5, 2, 9));
        assertThat(review.requests().getFirst().getPath()).isEqualTo("/internal/reviews/stats");
    }

    @Test
    void 받지_못하거나_값이_빠지면_ReviewUnavailableException이다() {
        review.respond(500, "{}");
        assertThatThrownBy(() -> clientAt(review.baseUrl()).stats()).isInstanceOf(ReviewUnavailableException.class);

        assertThatThrownBy(() -> clientAt(FakeHttpServer.closedBaseUrl()).stats())
                .isInstanceOf(ReviewUnavailableException.class);

        review.respond(200, "[{\"productId\": 5, \"count\": 2}]");
        assertThatThrownBy(() -> clientAt(review.baseUrl()).stats()).isInstanceOf(ReviewUnavailableException.class);
    }
}
