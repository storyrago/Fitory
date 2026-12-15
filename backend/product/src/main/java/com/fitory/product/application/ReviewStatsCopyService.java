package com.fitory.product.application;

import com.fitory.product.application.event.ReviewStatsChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 별점 사본을 고친다. 지금 버전보다 클 때만 덮어쓰므로 같은 이벤트가 두 번 오거나 순서가 바뀌어 와도 마지막 합계가 남는다.
 * 그래서 처리 기록(processed_events)을 두지 않는다.
 */
@Service
public class ReviewStatsCopyService {

    private static final Logger log = LoggerFactory.getLogger(ReviewStatsCopyService.class);

    private final JdbcClient jdbc;

    public ReviewStatsCopyService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 덮어썼으면 true. */
    @Transactional
    public boolean apply(ReviewStatsChangedEvent event) {
        int changed = jdbc.sql("""
                        INSERT INTO product_review_stats AS s (product_id, review_count, rating_sum, version)
                        VALUES (:productId, :reviewCount, :ratingSum, :version)
                        ON CONFLICT (product_id) DO UPDATE
                        SET review_count = EXCLUDED.review_count,
                            rating_sum = EXCLUDED.rating_sum,
                            version = EXCLUDED.version
                        WHERE s.version < EXCLUDED.version""")
                .param("productId", event.productId())
                .param("reviewCount", event.reviewCount())
                .param("ratingSum", event.ratingSum())
                .param("version", event.version())
                .update();
        if (changed == 0) {
            log.info("상품 {}의 별점 사본이 이미 버전 {} 이상이라 넘어갑니다", event.productId(), event.version());
        }
        return changed == 1;
    }
}
