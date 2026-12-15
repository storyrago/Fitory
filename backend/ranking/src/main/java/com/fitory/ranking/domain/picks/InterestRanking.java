package com.fitory.ranking.domain.picks;

import com.fitory.ranking.domain.SubTypes;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** 관심 점수(4단계 설계서 5.2, 5-A 설계서 5.4). 점수 = 조회 행 수 + 구매 가중치 × 구매 줄 수 + 찜 가중치 × 찜 수. */
public final class InterestRanking {

    public record Interest(String subType, int score) {
    }

    private record Scored(String subType, int score, LocalDate lastViewed, int sortOrder) {
    }

    /** 점수가 높은 순, 같으면 최근 조회가 늦은 순(조회 없음은 뒤), 그다음 코드 표 순서. */
    private static final Comparator<Scored> ORDER = Comparator.comparingInt(Scored::score).reversed()
            .thenComparing(Scored::lastViewed, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparingInt(Scored::sortOrder);

    private InterestRanking() {}

    /** 점수가 0보다 큰 세부 유형을 최대 max개. */
    public static List<Interest> top(List<SubTypeActivity> activity, int purchaseWeight, int wishWeight, int max) {
        return activity.stream()
                .map(a -> new Scored(a.subType(), a.views() + purchaseWeight * a.purchases() + wishWeight * a.wishes(),
                        a.lastViewed(), SubTypes.sortOrder(a.subType())))
                .filter(s -> s.score() > 0)
                .sorted(ORDER)
                .limit(max)
                .map(s -> new Interest(s.subType(), s.score()))
                .toList();
    }
}
