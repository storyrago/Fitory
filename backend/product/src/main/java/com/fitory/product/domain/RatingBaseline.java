package com.fitory.product.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 별점순에 쓰는 보정 평점의 기준값. 보정 평점 = (별점 합 + C × m) ÷ (후기 수 + m).
 * ranking의 RatingBaseline과 같은 식이다(4단계 설계서 5.4). 후기가 적은 상품의 평균이 C 쪽으로 당겨진다.
 *
 * @param averageRating C. 후기가 있는 상품 전체의 별점 합 ÷ 후기 수, 소수 둘째 자리
 * @param priorCount    m. 후기가 있는 상품의 후기 수 중앙값(반올림, 최소 1)
 */
public record RatingBaseline(BigDecimal averageRating, int priorCount) {

    /** 상품 하나의 후기 수와 별점 합. */
    public record ReviewStat(int reviewCount, long ratingSum) {
    }

    /** 후기가 하나도 없을 때. */
    public static final RatingBaseline DEFAULT = new RatingBaseline(new BigDecimal("4.00"), 1);

    public static RatingBaseline from(List<ReviewStat> stats) {
        List<ReviewStat> reviewed = stats.stream().filter(s -> s.reviewCount() > 0).toList();
        if (reviewed.isEmpty()) {
            return DEFAULT;
        }
        long ratingSum = reviewed.stream().mapToLong(ReviewStat::ratingSum).sum();
        long reviewSum = reviewed.stream().mapToLong(ReviewStat::reviewCount).sum();
        BigDecimal mean = BigDecimal.valueOf(ratingSum).divide(BigDecimal.valueOf(reviewSum), 2, RoundingMode.HALF_UP);

        List<Integer> counts = reviewed.stream().map(ReviewStat::reviewCount).sorted().toList();
        int n = counts.size();
        int median = n % 2 == 1 ? counts.get(n / 2) : (counts.get(n / 2 - 1) + counts.get(n / 2) + 1) / 2;
        return new RatingBaseline(mean, Math.max(1, median));
    }
}
