package com.fitory.size.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.FitEase;
import com.fitory.size.domain.FitEaseRepository;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.SizeChart;
import com.fitory.size.domain.SizeChartLabel;
import com.fitory.size.domain.SizeChartRepository;
import com.fitory.size.domain.SizeSystem;
import com.fitory.size.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SizeReferenceDataTest extends IntegrationTest {

    @Autowired
    SizeChartRepository charts;

    @Autowired
    FitEaseRepository fitEases;

    @Test
    void 상의_문자_L은_가슴둘레_93에서_101이다() {
        List<SizeChart> rows = charts.findBySystemAndLabel(SizeSystem.KR_TOP_LETTER, "L");

        assertThat(rows).hasSize(1);
        SizeChart l = rows.getFirst();
        assertThat(l.getItem()).isEqualTo(MeasurementItem.CHEST);
        assertThat(l.getMinCm()).isEqualByComparingTo("93.0");
        assertThat(l.getMaxCm()).isEqualByComparingTo("101.0");
        assertThat(l.midCm()).isEqualByComparingTo("97.00");
        assertThat(l.getSource()).contains("권채령");
    }

    @Test
    void 바지_문자_M은_허리와_엉덩이가_있다() {
        Map<MeasurementItem, SizeChart> rows = charts.findBySystemAndLabel(SizeSystem.KR_BOTTOM_LETTER, "M").stream()
                .collect(Collectors.toMap(SizeChart::getItem, r -> r));

        assertThat(rows).containsOnlyKeys(MeasurementItem.WAIST, MeasurementItem.HIP);
        assertThat(rows.get(MeasurementItem.WAIST).getMinCm()).isEqualByComparingTo("70.0");
        assertThat(rows.get(MeasurementItem.WAIST).getMaxCm()).isEqualByComparingTo("80.0");
        assertThat(rows.get(MeasurementItem.HIP).getMinCm()).isEqualByComparingTo("90.8");
        assertThat(rows.get(MeasurementItem.HIP).getMaxCm()).isEqualByComparingTo("90.8");
    }

    @Test
    void 라벨은_표기별로_작은_사이즈부터_나온다() {
        Map<SizeSystem, List<String>> labels = charts.findLabels().stream()
                .collect(Collectors.groupingBy(SizeChartLabel::system,
                        Collectors.mapping(SizeChartLabel::label, Collectors.toList())));

        assertThat(labels.get(SizeSystem.KR_TOP_LETTER)).containsExactly("M", "L", "XL");
        assertThat(labels.get(SizeSystem.KR_TOP_NUMBER)).containsExactly("85", "90", "95", "100", "105", "110");
        assertThat(labels.get(SizeSystem.KR_BOTTOM_LETTER)).containsExactly("M", "L", "XL");
        assertThat(labels.get(SizeSystem.KR_BOTTOM_INCH))
                .containsExactly("28", "29", "30", "31", "32", "33", "34", "35", "36");
    }

    @Test
    void 표에_있는_라벨만_있다고_답한다() {
        assertThat(charts.existsBySystemAndLabel(SizeSystem.KR_TOP_LETTER, "XXXL")).isFalse();
        assertThat(charts.existsBySystemAndLabel(SizeSystem.KR_TOP_NUMBER, "L")).isFalse();
        assertThat(charts.existsBySystemAndLabel(SizeSystem.KR_TOP_NUMBER, "95")).isTrue();
    }

    @Test
    void 여유분은_출처와_가설_여부를_가진다() {
        FitEase slim = fitEases.find(Category.TOP, Fit.SLIM, MeasurementItem.CHEST).orElseThrow();
        assertThat(slim.getEaseCm()).isEqualByComparingTo("6.0");
        assertThat(slim.isHypothesis()).isFalse();

        FitEase over = fitEases.find(Category.TOP, Fit.OVER, MeasurementItem.CHEST).orElseThrow();
        assertThat(over.getEaseCm()).isEqualByComparingTo("30.0");
        assertThat(over.isHypothesis()).isTrue();

        FitEase hip = fitEases.find(Category.BOTTOM, Fit.REGULAR, MeasurementItem.HIP).orElseThrow();
        assertThat(hip.getEaseCm()).isEqualByComparingTo("4.0");
        assertThat(hip.isHypothesis()).isFalse();

        assertThat(fitEases.find(Category.OUTER, Fit.REGULAR, MeasurementItem.CHEST)).isEmpty();

        List<FitEase> all = fitEases.findAll();
        assertThat(all).hasSize(12);
        assertThat(all).allSatisfy(e -> assertThat(e.getSource()).isNotBlank());
    }

    @Test
    void 상의_가슴_여유분은_핏이_클수록_크다() {
        List<BigDecimal> eases = fitEases.findAll().stream()
                .filter(e -> e.getCategory() == Category.TOP)
                .sorted(Comparator.comparing(FitEase::getFit))
                .map(FitEase::getEaseCm)
                .toList();

        assertThat(eases).isSortedAccordingTo(Comparator.naturalOrder());
        assertThat(eases).hasSize(4);
    }
}
