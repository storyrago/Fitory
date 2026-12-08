package com.fitory.size.domain.recommend;

import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 추천에 쓰는 옷 한 벌. 기준 옷이거나 평소 사이즈로 만든 가상의 옷이다.
 * 평소 사이즈면 garmentId, subType, shoulderType, silhouette이 null이다. fit이 null이면 REGULAR로 본다.
 */
public record Candidate(String name, Long garmentId, boolean usualSize, SubType subType, Fit fit,
                        ShoulderType shoulderType, Silhouette silhouette,
                        Map<MeasurementItem, BigDecimal> measurements) {

    public Candidate {
        measurements = Map.copyOf(measurements);
    }
}
