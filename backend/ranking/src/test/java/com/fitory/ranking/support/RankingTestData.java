package com.fitory.ranking.support;

import com.fitory.ranking.domain.SubTypes;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;

/** ranking_db에 직접 넣는다. 카테고리는 세부 유형에서 찾는다. */
public final class RankingTestData {

    private RankingTestData() {}

    /** 1월 1일 출시, 후기 없음. */
    public static void stat(JdbcClient jdbc, long id, String subType, int sales) {
        stat(jdbc, id, subType, sales, 0, 0, Stats.OLD);
    }

    public static void stat(JdbcClient jdbc, long id, String subType, int sales, int reviewCount, long ratingSum,
                            LocalDate launchedAt) {
        jdbc.sql("""
                INSERT INTO product_stats (product_id, category, sub_type, launched_at, sales_30d, review_count,
                                           rating_sum, synced_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, now())""")
                .params(id, SubTypes.of(subType).orElseThrow().category().name(), subType, launchedAt, sales,
                        reviewCount, ratingSum)
                .update();
    }

    /** 이 줄이 있으면 "동기화한 적 있음"이다. */
    public static void baseline(JdbcClient jdbc, String mean, int prior) {
        jdbc.sql("INSERT INTO rating_baseline (id, mean_rating, prior_count, synced_at) VALUES (1, ?, ?, now())")
                .params(new BigDecimal(mean), prior)
                .update();
    }
}
