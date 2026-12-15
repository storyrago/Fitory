package com.fitory.review.application;

import com.fitory.review.domain.ProductReviewStats;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 상품별 후기 합계에 늘고 준 양을 더하고 합계 이벤트를 아웃박스에 넣는다. 후기를 바꾸는 트랜잭션 안에서만 부른다.
 * 합계 줄을 잠그고 더하므로 같은 상품의 후기를 동시에 써도 서로 덮어쓰지 않는다.
 */
@Component
public class ReviewStatsWriter {

    /**
     * 늘기만 하는 경우(쓰기, 별점 올리기). 줄이 없으면 만든다. PostgreSQL은 ON CONFLICT여도 넣으려는 행의 CHECK를
     * 먼저 보므로 음수를 VALUES에 둘 수 없다.
     */
    private static final String UPSERT = """
            INSERT INTO product_review_stats AS s (product_id, review_count, rating_sum, version)
            VALUES (:productId, :count, :rating, 1)
            ON CONFLICT (product_id) DO UPDATE
            SET review_count = s.review_count + EXCLUDED.review_count,
                rating_sum = s.rating_sum + EXCLUDED.rating_sum,
                version = s.version + 1
            RETURNING product_id, review_count, rating_sum, version""";

    /** 주는 양이 있는 경우(지우기, 숨기기, 별점 내리기). 숨기지 않은 후기가 있으니 줄이 이미 있다. */
    private static final String UPDATE = """
            UPDATE product_review_stats
            SET review_count = review_count + :count,
                rating_sum = rating_sum + :rating,
                version = version + 1
            WHERE product_id = :productId
            RETURNING product_id, review_count, rating_sum, version""";

    private final JdbcClient jdbc;
    private final ReviewEventOutbox outbox;

    public ReviewStatsWriter(JdbcClient jdbc, ReviewEventOutbox outbox) {
        this.jdbc = jdbc;
        this.outbox = outbox;
    }

    /** 둘 다 0이면 아무것도 하지 않는다(별점이 그대로인 수정). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void apply(long productId, int countDelta, int ratingDelta) {
        if (countDelta == 0 && ratingDelta == 0) {
            return;
        }
        ProductReviewStats stats = jdbc.sql(countDelta >= 0 && ratingDelta >= 0 ? UPSERT : UPDATE)
                .param("productId", productId)
                .param("count", countDelta)
                .param("rating", ratingDelta)
                .query((rs, n) -> new ProductReviewStats(rs.getLong("product_id"), rs.getInt("review_count"),
                        rs.getLong("rating_sum"), rs.getLong("version")))
                .single();
        outbox.statsChanged(stats);
    }
}
