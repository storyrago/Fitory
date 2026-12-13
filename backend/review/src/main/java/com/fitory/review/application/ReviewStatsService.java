package com.fitory.review.application;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** ranking이 5분마다 받는 상품별 후기 통계. 숨긴 후기는 뺀다. */
@Service
public class ReviewStatsService {

    private final JdbcClient jdbc;

    public ReviewStatsService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<ReviewStatView> stats() {
        return jdbc.sql("""
                        SELECT product_id, count(*) AS review_count, sum(rating) AS rating_sum
                        FROM reviews
                        WHERE hidden = false
                        GROUP BY product_id
                        ORDER BY product_id""")
                .query((rs, n) -> new ReviewStatView(rs.getLong("product_id"), rs.getInt("review_count"),
                        rs.getLong("rating_sum")))
                .list();
    }
}
