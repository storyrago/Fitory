package com.fitory.size.domain.recommend;

import com.fitory.size.domain.MeasurementItem;
import java.util.Map;

/** 6.3~6.5를 적용한 후보. values는 비교할 항목의 cm 값(뺀 항목은 없다), weight는 6.5의 배율을 곱한 값. */
record AdjustedCandidate(Candidate source, double weight, Map<MeasurementItem, Double> values) {

    AdjustedCandidate {
        values = Map.copyOf(values);
    }
}
