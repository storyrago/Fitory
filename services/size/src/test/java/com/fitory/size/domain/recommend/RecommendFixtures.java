package com.fitory.size.domain.recommend;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.FitFeedback;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 손으로 만든 상품과 옷. 시드(SeedGenerator)의 상수를 쓰지 않는다. */
final class RecommendFixtures {

    private RecommendFixtures() {}

    /** cm(CHEST, 54.0, TOTAL_LENGTH, 71.0)처럼 항목과 값을 번갈아 쓴다. */
    static Map<MeasurementItem, BigDecimal> cm(Object... itemAndValue) {
        Map<MeasurementItem, BigDecimal> m = new EnumMap<>(MeasurementItem.class);
        for (int i = 0; i < itemAndValue.length; i += 2) {
            m.put((MeasurementItem) itemAndValue[i], BigDecimal.valueOf(((Number) itemAndValue[i + 1]).doubleValue()));
        }
        return m;
    }

    /** 어깨 NORMAL, 실루엣 없음인 상의·아우터 기준 옷. 이름은 "옷{번호}". */
    static Candidate garment(long id, SubType subType, Fit fit, Map<MeasurementItem, BigDecimal> measurements) {
        return new Candidate("옷" + id, id, false, subType, fit, ShoulderType.NORMAL, null, measurements);
    }

    /** 실루엣이 있는 바지 기준 옷. */
    static Candidate pants(long id, SubType subType, Fit fit, Silhouette silhouette,
                           Map<MeasurementItem, BigDecimal> measurements) {
        return new Candidate("바지" + id, id, false, subType, fit, null, silhouette, measurements);
    }

    /** 보고 있는 상품과 같은 카테고리의 평소 사이즈. 상의·바지 테스트에서 쓴다. */
    static Candidate usualSize(String label, Fit fit, Map<MeasurementItem, BigDecimal> measurements) {
        Category category = measurements.containsKey(MeasurementItem.CHEST) ? Category.TOP : Category.BOTTOM;
        return new Candidate("평소 사이즈 " + label, null, true, category, null, fit, null, null, null, measurements);
    }

    /** 상의 평소 사이즈. 아우터 상품에서 다른 카테고리 후보로 쓰인다. */
    static Candidate usualTop(String label, Fit fit, Map<MeasurementItem, BigDecimal> measurements) {
        return new Candidate("평소 사이즈 " + label, null, true, Category.TOP, null, fit, null, null, null, measurements);
    }

    /** 같은 옷에 핏 표시만 붙인다. */
    static Candidate withFeedback(Candidate c, FitFeedback feedback) {
        return new Candidate(c.name(), c.garmentId(), c.usualSize(), c.sourceCategory(), c.subType(), c.fit(),
                feedback, c.shoulderType(), c.silhouette(), c.measurements());
    }

    static TargetProduct outer(SubType subType, Fit fit, List<SizeOption> sizes) {
        return new TargetProduct(Category.OUTER, subType, fit, ShoulderType.NORMAL, null, sizes);
    }

    static TargetProduct top(SubType subType, Fit fit, List<SizeOption> sizes) {
        return new TargetProduct(Category.TOP, subType, fit, ShoulderType.NORMAL, null, sizes);
    }

    static TargetProduct bottom(SubType subType, Fit fit, Silhouette silhouette, List<SizeOption> sizes) {
        return new TargetProduct(Category.BOTTOM, subType, fit, null, silhouette, sizes);
    }

    /** 사이즈표. sizes("S", "M", "L", "XL").item(CHEST, 50, 52.5, 55, 57.5).build() */
    static SizeTable sizes(String... labels) {
        return new SizeTable(labels);
    }

    static final class SizeTable {
        private final String[] labels;
        private final Map<MeasurementItem, double[]> items = new LinkedHashMap<>();

        private SizeTable(String[] labels) {
            this.labels = labels;
        }

        SizeTable item(MeasurementItem item, double... values) {
            if (values.length != labels.length) {
                throw new IllegalArgumentException("사이즈 수와 값 수가 다릅니다");
            }
            items.put(item, values);
            return this;
        }

        List<SizeOption> build() {
            List<SizeOption> out = new ArrayList<>();
            for (int i = 0; i < labels.length; i++) {
                Map<MeasurementItem, BigDecimal> m = new EnumMap<>(MeasurementItem.class);
                for (Map.Entry<MeasurementItem, double[]> e : items.entrySet()) {
                    m.put(e.getKey(), BigDecimal.valueOf(e.getValue()[i]));
                }
                out.add(new SizeOption(i + 1, labels[i], m));
            }
            return out;
        }
    }
}
