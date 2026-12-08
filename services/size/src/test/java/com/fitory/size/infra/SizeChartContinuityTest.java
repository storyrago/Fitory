package com.fitory.size.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.SizeChart;
import com.fitory.size.domain.SizeChartLabel;
import com.fitory.size.domain.SizeChartRepository;
import com.fitory.size.domain.SizeSystem;
import com.fitory.size.support.IntegrationTest;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 성질 테스트(설계서 12.2): 같은 표기 체계의 사이즈 구간이 겹치거나 비지 않는다. */
class SizeChartContinuityTest extends IntegrationTest {

    @Autowired
    SizeChartRepository charts;

    @Test
    void 같은_표기_체계의_구간은_겹치거나_비지_않는다() {
        Map<SizeSystem, List<String>> labels = charts.findLabels().stream()
                .collect(Collectors.groupingBy(SizeChartLabel::system,
                        () -> new EnumMap<>(SizeSystem.class),
                        Collectors.mapping(SizeChartLabel::label, Collectors.toList())));
        assertThat(labels).containsOnlyKeys(SizeSystem.values());

        for (Map.Entry<SizeSystem, List<String>> e : labels.entrySet()) {
            SizeSystem system = e.getKey();
            Map<MeasurementItem, List<SizeChart>> byItem = new EnumMap<>(MeasurementItem.class);
            Set<MeasurementItem> firstItems = null;
            for (String label : e.getValue()) {
                List<SizeChart> rows = charts.findBySystemAndLabel(system, label);
                Set<MeasurementItem> items = rows.stream().map(SizeChart::getItem).collect(Collectors.toSet());
                if (firstItems == null) {
                    firstItems = items;
                }
                assertThat(items).as("%s %s의 항목", system, label).isEqualTo(firstItems);
                rows.forEach(r -> byItem.computeIfAbsent(r.getItem(), k -> new ArrayList<>()).add(r));
            }

            for (Map.Entry<MeasurementItem, List<SizeChart>> item : byItem.entrySet()) {
                List<SizeChart> rows = item.getValue();
                boolean points = rows.stream().allMatch(r -> r.getMinCm().compareTo(r.getMaxCm()) == 0);
                for (int i = 0; i + 1 < rows.size(); i++) {
                    SizeChart a = rows.get(i);
                    SizeChart b = rows.get(i + 1);
                    String where = system + " " + item.getKey() + " " + a.getLabel() + " → " + b.getLabel();
                    if (points) {
                        assertThat(b.getMinCm()).as(where).isGreaterThan(a.getMinCm());
                    } else {
                        assertThat(a.getMinCm()).as(where).isLessThan(a.getMaxCm());
                        assertThat(b.getMinCm()).as(where + " (겹침 또는 빈칸)").isEqualByComparingTo(a.getMaxCm());
                    }
                }
            }
        }
    }
}
