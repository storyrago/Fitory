package com.fitory.size.infra;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitEase;
import com.fitory.size.domain.FitEaseRepository;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.SizeChartRepository;
import com.fitory.size.domain.SizeSystem;
import com.fitory.size.domain.recommend.ChartRange;
import com.fitory.size.domain.recommend.EaseLookup;
import com.fitory.size.domain.recommend.SizeChartLookup;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** 평소 사이즈 변환이 쓰는 기준 데이터(size_charts, fit_eases)를 저장소에서 읽는다. */
@Component
public class SizeReferenceLookups implements SizeChartLookup, EaseLookup {

    private final SizeChartRepository charts;
    private final FitEaseRepository eases;

    public SizeReferenceLookups(SizeChartRepository charts, FitEaseRepository eases) {
        this.charts = charts;
        this.eases = eases;
    }

    @Override
    public Optional<ChartRange> find(SizeSystem system, String label, MeasurementItem item) {
        return charts.findBySystemAndLabel(system, label).stream()
                .filter(row -> row.getItem() == item)
                .findFirst()
                .map(row -> new ChartRange(row.getMinCm(), row.getMaxCm()));
    }

    @Override
    public Optional<BigDecimal> find(Category category, Fit fit, MeasurementItem item) {
        return eases.find(category, fit, item).map(FitEase::getEaseCm);
    }
}
