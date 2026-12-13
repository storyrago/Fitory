package com.fitory.ranking.support;

import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.SubTypes;
import java.time.LocalDate;

/** 단위 테스트용 ProductStat. 카테고리는 세부 유형에서 찾는다. */
public final class Stats {

    public static final LocalDate OLD = LocalDate.parse("2026-01-01");

    private Stats() {}

    /** 1월 1일 출시, 후기 없음. */
    public static ProductStat stat(long id, String subType, int sales) {
        return stat(id, subType, sales, 0, 0, OLD);
    }

    public static ProductStat stat(long id, String subType, int sales, int reviewCount, long ratingSum,
                                   LocalDate launchedAt) {
        return new ProductStat(id, SubTypes.of(subType).orElseThrow().category(), subType, launchedAt, sales,
                reviewCount, ratingSum);
    }
}
