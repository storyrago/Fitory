package com.fitory.ranking.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 보정 평점의 기준값. 보정 평점 = (별점 합 + C × m) ÷ (후기 수 + m).
 * IMDb Top 250의 가중 평점과 같은 식이다. 근거는 설계서 5.4와 README.
 *
 * @param meanRating C. 전체 별점 평균, 소수 둘째 자리
 * @param priorCount m. 후기가 있는 상품의 후기 수 중앙값(반올림, 최소 1)
 */
public record RatingBaseline(BigDecimal meanRating, int priorCount) {

    /** 후기가 하나도 없을 때. */
    public static final RatingBaseline DEFAULT = new RatingBaseline(new BigDecimal("4.00"), 1);

    public static RatingBaseline from(List<ProductStat> stats) {
        List<ProductStat> reviewed = stats.stream().filter(s -> s.reviewCount() > 0).toList();
        if (reviewed.isEmpty()) {
            return DEFAULT;
        }
        long ratingSum = reviewed.stream().mapToLong(ProductStat::ratingSum).sum();
        long reviewSum = reviewed.stream().mapToLong(ProductStat::reviewCount).sum();
        BigDecimal mean = BigDecimal.valueOf(ratingSum).divide(BigDecimal.valueOf(reviewSum), 2, RoundingMode.HALF_UP);

        List<Integer> counts = reviewed.stream().map(ProductStat::reviewCount).sorted().toList();
        int n = counts.size();
        int median = n % 2 == 1 ? counts.get(n / 2) : (counts.get(n / 2 - 1) + counts.get(n / 2) + 1) / 2;
        return new RatingBaseline(mean, Math.max(1, median));
    }

    public double adjusted(ProductStat s) {
        double c = meanRating.doubleValue();
        return (s.ratingSum() + c * priorCount) / (s.reviewCount() + priorCount);
    }
}
