package com.fitory.ranking.infra.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fitory.ranking.application.review.ReviewStatsRow;
import com.fitory.ranking.application.review.ReviewUnavailableException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpReviewClient implements ReviewClient {

    private static final Logger log = LoggerFactory.getLogger(HttpReviewClient.class);

    private final RestClient reviewClient;

    public HttpReviewClient(@Qualifier("reviewClient") RestClient reviewClient) {
        this.reviewClient = reviewClient;
    }

    @Override
    public List<ReviewStatsRow> stats() {
        List<StatsBody> body;
        try {
            body = reviewClient.get().uri("/internal/reviews/stats").retrieve()
                    .body(new ParameterizedTypeReference<List<StatsBody>>() {});
        } catch (RestClientException e) {
            log.warn("review에서 후기 통계를 받지 못했습니다: {}", e.getMessage());
            throw new ReviewUnavailableException("review에서 후기 통계를 받지 못했습니다", e);
        }
        if (body == null) {
            throw new ReviewUnavailableException("review 통계 응답이 비어 있습니다", null);
        }
        return body.stream().map(b -> {
            if (b == null || b.productId() == null || b.count() == null || b.ratingSum() == null) {
                throw new ReviewUnavailableException("review 통계 응답에 필요한 값이 없습니다", null);
            }
            return new ReviewStatsRow(b.productId(), b.count(), b.ratingSum());
        }).toList();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record StatsBody(Long productId, Integer count, Long ratingSum) {
    }
}
