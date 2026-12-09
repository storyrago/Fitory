package com.fitory.size.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReferenceGarmentTest {

    private static ReferenceGarment garment(int quantity) {
        return new ReferenceGarment(3, 1, 10, 12, 45, "브랜드A", "반팔티", "L",
                Category.TOP, SubType.SHORT_SLEEVE_TEE, Fit.REGULAR, ShoulderType.NORMAL, null,
                quantity, Instant.parse("2026-12-08T10:00:00Z"),
                Map.of(MeasurementItem.CHEST, new BigDecimal("55.0"), MeasurementItem.TOTAL_LENGTH, new BigDecimal("72.0")));
    }

    @Test
    void 새_기준_옷은_포함되어_있고_남은_수량은_주문_수량이다() {
        ReferenceGarment g = garment(2);

        assertThat(g.isIncluded()).isTrue();
        assertThat(g.getCancelledQuantity()).isZero();
        assertThat(g.remainingQuantity()).isEqualTo(2);
        assertThat(g.isUsable()).isTrue();
    }

    @Test
    void 취소하면_남은_수량이_줄고_0이면_쓰지_않는다() {
        ReferenceGarment g = garment(2);

        g.cancel(1);
        assertThat(g.remainingQuantity()).isEqualTo(1);
        assertThat(g.isUsable()).isTrue();

        g.cancel(1);
        assertThat(g.remainingQuantity()).isZero();
        assertThat(g.isUsable()).isFalse();
    }

    @Test
    void 남은_수량은_0_아래로_내려가지_않는다() {
        ReferenceGarment g = garment(2);

        g.cancel(5);

        assertThat(g.getCancelledQuantity()).isEqualTo(2);
        assertThat(g.remainingQuantity()).isZero();
    }

    @Test
    void 취소_수량은_1_이상이다() {
        assertThatThrownBy(() -> garment(2).cancel(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 기준에서_빼면_남은_수량이_있어도_쓰지_않는다() {
        ReferenceGarment g = garment(2);

        g.setIncluded(false);
        assertThat(g.isUsable()).isFalse();

        g.setIncluded(true);
        assertThat(g.isUsable()).isTrue();
    }

    @Test
    void 실측은_밖에서_바꿀_수_없다() {
        ReferenceGarment g = garment(1);

        assertThat(g.getMeasurements()).containsOnlyKeys(MeasurementItem.CHEST, MeasurementItem.TOTAL_LENGTH);
        assertThatThrownBy(() -> g.getMeasurements().put(MeasurementItem.SLEEVE, BigDecimal.ONE))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void 주문_수량은_1_이상이다() {
        assertThatThrownBy(() -> garment(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 핏_표시를_붙이면_시각을_남기고_지우면_둘_다_비운다() {
        ReferenceGarment g = garment(1);
        Instant at = Instant.parse("2026-12-09T01:00:00Z");

        assertThat(g.getFitFeedback()).isNull();
        assertThat(g.getFitFeedbackAt()).isNull();

        g.markFitFeedback(FitFeedback.GOOD, at);
        assertThat(g.getFitFeedback()).isEqualTo(FitFeedback.GOOD);
        assertThat(g.getFitFeedbackAt()).isEqualTo(at);

        g.markFitFeedback(null, at.plusSeconds(60));
        assertThat(g.getFitFeedback()).isNull();
        assertThat(g.getFitFeedbackAt()).isNull();
    }

    @Test
    void 핏_표시는_계산_포함_여부와_따로_움직인다() {
        ReferenceGarment g = garment(1);

        g.setIncluded(false);
        g.markFitFeedback(FitFeedback.TIGHT, Instant.parse("2026-12-09T01:00:00Z"));
        assertThat(g.isIncluded()).isFalse();
        assertThat(g.getFitFeedback()).isEqualTo(FitFeedback.TIGHT);

        g.setIncluded(true);
        assertThat(g.getFitFeedback()).isEqualTo(FitFeedback.TIGHT);
    }
}
