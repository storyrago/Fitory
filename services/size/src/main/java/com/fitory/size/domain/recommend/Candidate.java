package com.fitory.size.domain.recommend;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

/**
 * 추천에 쓰는 옷 한 벌. 기준 옷이거나 평소 사이즈로 만든 가상의 옷이다.
 * sourceCategory는 이 옷의 카테고리다. 평소 사이즈는 변환한 카테고리이며, 아우터 상품을 볼 때는 TOP이다.
 * 평소 사이즈면 garmentId, subType, fitFeedback, shoulderType, silhouette이 null이다. fit이 null이면 REGULAR로 본다.
 * fitFeedback이 null이면 핏 표시가 없다.
 */
public record Candidate(String name, Long garmentId, boolean usualSize, Category sourceCategory, SubType subType,
                        Fit fit, FitFeedback fitFeedback, ShoulderType shoulderType, Silhouette silhouette,
                        Map<MeasurementItem, BigDecimal> measurements) {

    public Candidate {
        Objects.requireNonNull(sourceCategory, "sourceCategory");
        measurements = Map.copyOf(measurements);
    }

    /** 테스트용 짧은 생성자(2-A 모양). 카테고리는 세부 유형에서 정하고 핏 표시는 없다. */
    public Candidate(String name, Long garmentId, boolean usualSize, SubType subType, Fit fit,
                     ShoulderType shoulderType, Silhouette silhouette, Map<MeasurementItem, BigDecimal> measurements) {
        this(name, garmentId, usualSize, Objects.requireNonNull(subType, "subType").category(), subType, fit, null,
                shoulderType, silhouette, measurements);
    }

    /** 보고 있는 상품과 카테고리가 다른 후보인가. 2-B에서는 아우터 상품의 상의 후보뿐이다. */
    public boolean crossCategory(Category productCategory) {
        return sourceCategory != productCategory;
    }
}
