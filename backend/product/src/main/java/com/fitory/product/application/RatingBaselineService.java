package com.fitory.product.application;

import com.fitory.product.domain.RatingBaseline;
import com.fitory.product.domain.RatingBaseline.ReviewStat;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 보정 평점의 기준값. 별점 사본이 바뀔 때마다 다시 세지 않고 정해진 간격으로 다시 계산한다.
 * 판매 중인 상품의 후기만 쓴다(ranking과 같다).
 */
@Service
public class RatingBaselineService {

    private final JdbcClient jdbc;

    public RatingBaselineService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 한 번도 계산하지 않았으면 DEFAULT. */
    @Transactional(readOnly = true)
    public RatingBaseline current() {
        return jdbc.sql("SELECT average_rating, prior_count FROM product_rating_baseline WHERE id = 1")
                .query((rs, n) -> new RatingBaseline(rs.getBigDecimal("average_rating"), rs.getInt("prior_count")))
                .optional()
                .orElse(RatingBaseline.DEFAULT);
    }

    @Transactional
    public RatingBaseline refresh() {
        List<ReviewStat> stats = jdbc.sql("""
                        SELECT s.review_count, s.rating_sum
                        FROM product_review_stats s
                        JOIN products p ON p.id = s.product_id
                        WHERE p.status = 'ON_SALE' AND s.review_count > 0""")
                .query((rs, n) -> new ReviewStat(rs.getInt("review_count"), rs.getLong("rating_sum")))
                .list();
        RatingBaseline baseline = RatingBaseline.from(stats);
        jdbc.sql("""
                        INSERT INTO product_rating_baseline (id, average_rating, prior_count, updated_at)
                        VALUES (1, :average, :prior, now())
                        ON CONFLICT (id) DO UPDATE
                        SET average_rating = EXCLUDED.average_rating,
                            prior_count = EXCLUDED.prior_count,
                            updated_at = EXCLUDED.updated_at""")
                .param("average", baseline.averageRating())
                .param("prior", baseline.priorCount())
                .update();
        return baseline;
    }
}
