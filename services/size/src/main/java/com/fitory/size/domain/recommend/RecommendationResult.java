package com.fitory.size.domain.recommend;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.FitPreference;
import com.fitory.size.domain.MeasurementItem;
import java.util.List;

/**
 * 추천 결과. 공통 계약 D의 응답과 같은 모양이고, 숫자 반올림은 응답을 만들 때 한다.
 * ladder와 summary는 RECOMMENDED, CLOSE, TOO_SMALL, TOO_LARGE에서만 있고, differences는 SINGLE_SIZE에서만 채운다.
 */
public record RecommendationResult(RecommendationStatus status, Category category, List<String> sizes,
                                   FitPreference preference, int garmentCount, boolean usesUsualSize,
                                   Ladder ladder, Summary summary, List<Difference> differences,
                                   List<MeasurementItem> missingItems, NoDataReason noDataReason) {

    /** position은 0부터 매긴 사이즈 번호 위의 전체 위치. points는 옷 한 벌당 하나. */
    public record Ladder(List<String> sizeLabels, double position, List<Point> points) {}

    public record Point(Long garmentId, String name, boolean usualSize, double position) {}

    /** 보여 주는 추천 사이즈보다 작은 쪽, 큰 쪽 기준 옷 수와 그 사이즈에 가장 가까운 기준 옷. 평소 사이즈는 세지 않는다. */
    public record Summary(int smallerCount, int largerCount, String closestGarmentName) {}

    /** 상품 − 후보 가중 평균. 0.5cm 단위. */
    public record Difference(MeasurementItem item, double cm) {}

    public RecommendationResult {
        sizes = List.copyOf(sizes);
        differences = List.copyOf(differences);
        missingItems = List.copyOf(missingItems);
    }

    public static RecommendationResult loginRequired() {
        return new RecommendationResult(RecommendationStatus.LOGIN_REQUIRED, null, List.of(), null, 0, false,
                null, null, List.of(), List.of(), null);
    }

    public static RecommendationResult noData(Category category, NoDataReason reason) {
        return new RecommendationResult(RecommendationStatus.NO_DATA, category, List.of(), null, 0, false,
                null, null, List.of(), List.of(), reason);
    }
}
