package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.HIP;
import static com.fitory.size.domain.MeasurementItem.WAIST;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.SizeSystem;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UsualSizeConverterTest {

    /** 손으로 만든 표. 상의 L 가슴 98~104, 상의 100 가슴 98~102, 바지 M 허리 76~80 엉덩이 92~96. */
    private static final SizeChartLookup CHARTS = (system, label, item) -> {
        if (system == SizeSystem.KR_TOP_LETTER && label.equals("L") && item == CHEST) {
            return range("98", "104");
        }
        if (system == SizeSystem.KR_TOP_NUMBER && label.equals("100") && item == CHEST) {
            return range("98", "102");
        }
        if (system == SizeSystem.KR_BOTTOM_LETTER && label.equals("M") && item == WAIST) {
            return range("76", "80");
        }
        if (system == SizeSystem.KR_BOTTOM_LETTER && label.equals("M") && item == HIP) {
            return range("92", "96");
        }
        return Optional.empty();
    };

    /** 손으로 만든 여유분. 상의 가슴 레귤러 10, 세미오버 16 / 바지 허리 2, 엉덩이 6. */
    private static final EaseLookup EASES = (category, fit, item) -> {
        if (category == Category.TOP && item == CHEST) {
            return switch (fit) {
                case REGULAR -> Optional.of(new BigDecimal("10"));
                case SEMI_OVER -> Optional.of(new BigDecimal("16"));
                default -> Optional.empty();
            };
        }
        if (category == Category.BOTTOM && fit == Fit.REGULAR && item == WAIST) {
            return Optional.of(new BigDecimal("2"));
        }
        if (category == Category.BOTTOM && fit == Fit.REGULAR && item == HIP) {
            return Optional.of(new BigDecimal("6"));
        }
        return Optional.empty();
    };

    private final UsualSizeConverter converter = new UsualSizeConverter(CHARTS, EASES);

    private static Optional<ChartRange> range(String min, String max) {
        return Optional.of(new ChartRange(new BigDecimal(min), new BigDecimal(max)));
    }

    private static BigDecimal value(Candidate c, MeasurementItem item) {
        return c.measurements().get(item);
    }

    @Test
    void 상의_문자_라벨은_가슴_가운데에_여유분을_더해_둘로_나눈다() {
        Candidate c = converter.toCandidate(SizeSystem.KR_TOP_LETTER, "L", Category.TOP, Fit.REGULAR).orElseThrow();

        // (101 + 10) ÷ 2
        assertThat(value(c, CHEST)).isEqualByComparingTo("55.5");
        assertThat(c.measurements()).containsOnlyKeys(CHEST);
        assertThat(c.usualSize()).isTrue();
        assertThat(c.garmentId()).isNull();
        assertThat(c.subType()).isNull();
        assertThat(c.fit()).isEqualTo(Fit.REGULAR);
        assertThat(c.name()).isEqualTo("평소 사이즈 L");
    }

    @Test
    void 상의_숫자_라벨도_가슴을_만든다() {
        Candidate c = converter.toCandidate(SizeSystem.KR_TOP_NUMBER, "100", Category.TOP, Fit.REGULAR)
                .orElseThrow();

        assertThat(value(c, CHEST)).isEqualByComparingTo("55");
    }

    @Test
    void 핏이_비어_있으면_레귤러_여유분을_쓴다() {
        Candidate c = converter.toCandidate(SizeSystem.KR_TOP_LETTER, "L", Category.TOP, null).orElseThrow();

        assertThat(value(c, CHEST)).isEqualByComparingTo("55.5");
        assertThat(c.fit()).isEqualTo(Fit.REGULAR);
    }

    @Test
    void 평소_핏이_세미오버면_그_핏의_여유분을_쓰고_후보의_핏도_세미오버다() {
        Candidate c = converter.toCandidate(SizeSystem.KR_TOP_LETTER, "L", Category.TOP, Fit.SEMI_OVER)
                .orElseThrow();

        assertThat(value(c, CHEST)).isEqualByComparingTo("58.5");
        assertThat(c.fit()).isEqualTo(Fit.SEMI_OVER);
    }

    @Test
    void 바지_인치_라벨은_라벨에_1_75를_더해_cm_단면으로_바꾼다() {
        Candidate c = converter.toCandidate(SizeSystem.KR_BOTTOM_INCH, "32", Category.BOTTOM, null).orElseThrow();

        // (32 + 1.75) × 2.54 ÷ 2
        assertThat(value(c, WAIST)).isEqualByComparingTo("42.8625");
        assertThat(c.measurements()).containsOnlyKeys(WAIST);
    }

    @Test
    void 바지_문자_라벨은_허리와_엉덩이를_만든다() {
        Candidate c = converter.toCandidate(SizeSystem.KR_BOTTOM_LETTER, "M", Category.BOTTOM, Fit.REGULAR)
                .orElseThrow();

        // 허리 (78 + 2) ÷ 2, 엉덩이 (94 + 6) ÷ 2
        assertThat(value(c, WAIST)).isEqualByComparingTo("40");
        assertThat(value(c, HIP)).isEqualByComparingTo("50");
        assertThat(c.measurements()).containsOnlyKeys(WAIST, HIP);
    }

    @Test
    void 아우터와_맞지_않는_카테고리와_표에_없는_라벨은_만들지_않는다() {
        assertThat(converter.toCandidate(SizeSystem.KR_TOP_LETTER, "L", Category.OUTER, null)).isEmpty();
        assertThat(converter.toCandidate(SizeSystem.KR_TOP_LETTER, "L", Category.BOTTOM, null)).isEmpty();
        assertThat(converter.toCandidate(SizeSystem.KR_BOTTOM_INCH, "32", Category.TOP, null)).isEmpty();
        assertThat(converter.toCandidate(SizeSystem.KR_TOP_LETTER, "XXXL", Category.TOP, null)).isEmpty();
        assertThat(converter.toCandidate(null, null, Category.TOP, null)).isEmpty();
    }
}
