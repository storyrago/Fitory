package com.fitory.ranking.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** product_stats 한 줄. 판매 중인 상품의 최근 30일 판매량과 후기 통계. */
public record ProductStat(long productId, Category category, String subType, LocalDate launchedAt, int sales30d,
                          int reviewCount, long ratingSum) {

    /** 보정하지 않은 평균 별점. 소수 첫째 자리로 반올림한다(후기 요약과 같다). 후기가 없으면 null. */
    public Double averageRating() {
        if (reviewCount == 0) {
            return null;
        }
        return BigDecimal.valueOf(ratingSum)
                .divide(BigDecimal.valueOf(reviewCount), 1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
