package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.HIP;
import static com.fitory.size.domain.MeasurementItem.WAIST;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.MemberSizeProfile;
import com.fitory.size.domain.SizeSystem;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * 6.2 평소 사이즈를 가상의 옷으로 바꾼다. 상의는 가슴, 인치 바지는 허리, 문자 바지는 허리와 엉덩이만 만든다.
 * 길이, 어깨, 허벅지, 밑위, 밑단은 만들지 않는다. OUTER로는 변환하지 않는다. 아우터 상품은 CandidateReader가 TOP으로 변환한 후보를 쓴다(2-B 4.1).
 */
public class UsualSizeConverter {

    /**
     * 바지 인치 라벨은 실제 허리보다 1.5~2인치 작게 표기된다고 보고 가운데 값을 더한다.
     * 가설 값. 브랜드 사이즈표 대조 결과는 README "사이즈 추천 > 인치 공식 대조"에 있다. 값을 바꾸면 README 근거 표를 먼저 고친다.
     */
    private static final BigDecimal INCH_LABEL_OFFSET = new BigDecimal("1.75");
    private static final BigDecimal CM_PER_INCH = new BigDecimal("2.54");

    private final SizeChartLookup charts;
    private final EaseLookup eases;

    public UsualSizeConverter(SizeChartLookup charts, EaseLookup eases) {
        this.charts = charts;
        this.eases = eases;
    }

    public Optional<Candidate> toCandidate(MemberSizeProfile profile, Category category, Fit usualFit) {
        return switch (category) {
            case TOP -> toCandidate(profile.getTopSystem(), profile.getTopLabel(), category, usualFit);
            case BOTTOM -> toCandidate(profile.getBottomSystem(), profile.getBottomLabel(), category, usualFit);
            case OUTER -> Optional.empty();
        };
    }

    /** usualFit이 null이면 REGULAR. 카테고리와 표기가 맞지 않으면 빈 값. 표 기반 표기에서 표에 없는 라벨은 해당 항목을 만들지 못해 빈 값이 되고, 인치 바지는 숫자로 읽히는 라벨이면 표 없이 계산한다(라벨은 프로필을 저장할 때 검증한다). */
    public Optional<Candidate> toCandidate(SizeSystem system, String label, Category category, Fit usualFit) {
        if (system == null || label == null || category == Category.OUTER) {
            return Optional.empty();
        }
        Fit fit = usualFit == null ? Fit.REGULAR : usualFit;
        Map<MeasurementItem, BigDecimal> measurements = new EnumMap<>(MeasurementItem.class);
        switch (system) {
            case KR_TOP_LETTER, KR_TOP_NUMBER -> {
                if (category != Category.TOP) {
                    return Optional.empty();
                }
                section(system, label, CHEST, category, fit).ifPresent(cm -> measurements.put(CHEST, cm));
            }
            case KR_BOTTOM_INCH -> {
                if (category != Category.BOTTOM) {
                    return Optional.empty();
                }
                inchWaist(label).ifPresent(cm -> measurements.put(WAIST, cm));
            }
            case KR_BOTTOM_LETTER -> {
                if (category != Category.BOTTOM) {
                    return Optional.empty();
                }
                section(system, label, WAIST, category, fit).ifPresent(cm -> measurements.put(WAIST, cm));
                section(system, label, HIP, category, fit).ifPresent(cm -> measurements.put(HIP, cm));
            }
        }
        if (measurements.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Candidate("평소 사이즈 " + label, null, true, category, null, fit, null, null, null,
                measurements));
    }

    /** (표 범위의 가운데 + 여유분) ÷ 2 = 옷 단면. */
    private Optional<BigDecimal> section(SizeSystem system, String label, MeasurementItem item,
                                         Category category, Fit fit) {
        Optional<ChartRange> range = charts.find(system, label, item);
        Optional<BigDecimal> ease = eases.find(category, fit, item);
        if (range.isEmpty() || ease.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(range.get().middle().add(ease.get()).divide(BigDecimal.TWO));
    }

    /** (라벨 + 1.75) × 2.54 ÷ 2 = 허리 단면. */
    private static Optional<BigDecimal> inchWaist(String label) {
        try {
            BigDecimal inch = new BigDecimal(label.trim());
            return Optional.of(inch.add(INCH_LABEL_OFFSET).multiply(CM_PER_INCH).divide(BigDecimal.TWO));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
