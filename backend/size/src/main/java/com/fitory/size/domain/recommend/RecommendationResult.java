package com.fitory.size.domain.recommend;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.FitPreference;
import com.fitory.size.domain.MeasurementItem;
import java.util.List;

/**
 * 추천 결과. 공통 계약 D의 응답과 같은 모양이고, 숫자 반올림은 응답을 만들 때 한다.
 * ladder와 summary는 RECOMMENDED, CLOSE, TOO_SMALL, TOO_LARGE에서만 있고, differences는 SINGLE_SIZE에서만 채운다.
 * crossCategoryShare는 계산에 쓰인 후보 중 다른 카테고리(상의 → 아우터) 후보의 가중치 비중이고,
 * crossCategoryWarning은 아우터에서 그 비중이 설정값 이상인지다(2-B 4.4).
 */
public record RecommendationResult(RecommendationStatus status, Category category, List<String> sizes,
                                   FitPreference preference, int garmentCount, boolean usesUsualSize,
                                   double crossCategoryShare, boolean crossCategoryWarning,
                                   Ladder ladder, Summary summary, List<Difference> differences,
                                   List<MeasurementItem> missingItems, NoDataReason noDataReason) {

    /** position은 0부터 매긴 사이즈 번호 위의 전체 위치. points는 옷 한 벌당 하나. */
    public record Ladder(List<String> sizeLabels, double position, List<Point> points) {}

    /** sourceCategory는 그 옷의 카테고리. 화면은 상품과 다르면 다른 모양으로 그린다. */
    public record Point(Long garmentId, String name, boolean usualSize, Category sourceCategory, double position) {}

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
                0.0, false, null, null, List.of(), List.of(), null);
    }

    public static RecommendationResult noData(Category category, NoDataReason reason) {
        return new RecommendationResult(RecommendationStatus.NO_DATA, category, List.of(), null, 0, false,
                0.0, false, null, null, List.of(), List.of(), reason);
    }
}
