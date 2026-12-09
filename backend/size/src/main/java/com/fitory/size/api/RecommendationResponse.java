package com.fitory.size.api;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.FitPreference;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.recommend.NoDataReason;
import com.fitory.size.domain.recommend.RecommendationResult;
import com.fitory.size.domain.recommend.RecommendationResult.Difference;
import com.fitory.size.domain.recommend.RecommendationResult.Summary;
import com.fitory.size.domain.recommend.RecommendationStatus;
import com.fitory.size.domain.recommend.Recommender;
import java.util.List;

/** 공통 계약 D의 추천 응답. 위치는 소수 둘째 자리까지 반올림한다. null인 항목도 그대로 내보낸다. */
public record RecommendationResponse(RecommendationStatus status, Category category, List<String> sizes,
                                     FitPreference preference, Basis basis, LadderResponse ladder,
                                     Summary summary, List<Difference> differences,
                                     List<MeasurementItem> missingItems, NoDataReason noDataReason) {

    public record Basis(int garmentCount, boolean usesUsualSize, double crossCategoryShare,
                        boolean crossCategoryWarning) {}

    public record LadderResponse(List<String> sizeLabels, double position, List<PointResponse> points) {}

    public record PointResponse(Long garmentId, String name, boolean usualSize, Category sourceCategory,
                                double position) {}

    static RecommendationResponse from(RecommendationResult r) {
        LadderResponse ladder = r.ladder() == null ? null : new LadderResponse(r.ladder().sizeLabels(),
                round2(r.ladder().position()),
                r.ladder().points().stream()
                        .map(p -> new PointResponse(p.garmentId(), p.name(), p.usualSize(), p.sourceCategory(),
                                round2(p.position())))
                        .toList());
        return new RecommendationResponse(r.status(), r.category(), r.sizes(), r.preference(),
                new Basis(r.garmentCount(), r.usesUsualSize(), round2(r.crossCategoryShare()),
                        r.crossCategoryWarning()),
                ladder, r.summary(), r.differences(), r.missingItems(), r.noDataReason());
    }

    private static double round2(double value) {
        return Recommender.roundHalfUpAwayFromZero(value, 2);
    }
}
