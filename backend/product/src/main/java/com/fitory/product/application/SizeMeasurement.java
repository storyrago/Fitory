package com.fitory.product.application;

import com.fitory.product.domain.MeasurementItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 실측 항목 하나. JSON에서는 {"item": "CHEST", "valueCm": 55.0}이다. */
public record SizeMeasurement(MeasurementItem item, BigDecimal valueCm) {

    /** 항목 코드 순서(총장, 어깨, 가슴, 소매, 허리, 엉덩이, 허벅지, 밑위, 밑단)로 늘어놓는다. */
    static List<SizeMeasurement> of(Map<MeasurementItem, BigDecimal> measurements) {
        return measurements.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> new SizeMeasurement(e.getKey(), e.getValue()))
                .toList();
    }
}
