package com.fitory.size.domain.recommend;

import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.SizeSystem;
import java.util.Optional;

/** size_charts 조회. 계산 코드가 저장소를 모르게 한다. */
public interface SizeChartLookup {

    Optional<ChartRange> find(SizeSystem system, String label, MeasurementItem item);
}
