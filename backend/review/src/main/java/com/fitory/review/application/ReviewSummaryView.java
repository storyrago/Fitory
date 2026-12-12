package com.fitory.review.application;

import com.fitory.review.domain.ReviewSummaryRow;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** 후기 목록 위에 보이는 요약. averageRating은 소수 첫째 자리 반올림이고 후기가 없으면 null이다. */
public record ReviewSummaryView(long count, BigDecimal averageRating, FitCounts fit) {

    /** total은 핏을 고른 후기 수다. */
    public record FitCounts(long total, long loose, long good, long tight) {}

    static ReviewSummaryView of(ReviewSummaryRow row) {
        long loose = row.getLoose();
        long good = row.getGood();
        long tight = row.getTight();
        BigDecimal average = row.getAverage() == null ? null
                : BigDecimal.valueOf(row.getAverage()).setScale(1, RoundingMode.HALF_UP);
        return new ReviewSummaryView(row.getCount(), average,
                new FitCounts(loose + good + tight, loose, good, tight));
    }
}
