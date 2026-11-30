package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProductDraftTest {

    private final CodeTable codes = new CodeTable(
            List.of(new SubType("SHIRT", Category.TOP, "셔츠", 3), new SubType("VEST", Category.OUTER, "베스트", 12)),
            Map.of("SHIRT", List.of(MeasurementItem.TOTAL_LENGTH, MeasurementItem.SHOULDER, MeasurementItem.CHEST, MeasurementItem.SLEEVE),
                    "VEST", List.of(MeasurementItem.TOTAL_LENGTH, MeasurementItem.SHOULDER, MeasurementItem.CHEST)));

    private Map<MeasurementItem, BigDecimal> measurements(MeasurementItem... items) {
        Map<MeasurementItem, BigDecimal> m = new EnumMap<>(MeasurementItem.class);
        for (MeasurementItem item : items) {
            m.put(item, new BigDecimal("50.0"));
        }
        return m;
    }

    private ProductDraft draft(Category category, String subType, int listPrice, int discountRate, VariantDraft... variants) {
        return new ProductDraft(1L, category, subType, Fit.REGULAR, "상품", "설명", listPrice, discountRate,
                ProductStatus.ON_SALE, Instant.parse("2026-01-01T00:00:00Z"), List.of(), List.of(variants));
    }

    private VariantDraft shirtM() {
        return new VariantDraft("M", 1, measurements(MeasurementItem.TOTAL_LENGTH, MeasurementItem.SHOULDER,
                MeasurementItem.CHEST, MeasurementItem.SLEEVE), 10);
    }

    @Test
    void 규칙을_모두_지키면_위반이_없다() {
        assertThat(draft(Category.TOP, "SHIRT", 39900, 15, shirtM()).violations(codes)).isEmpty();
    }

    @Test
    void 카테고리와_세부_유형의_짝이_맞아야_한다() {
        assertThat(draft(Category.OUTER, "SHIRT", 39900, 15, shirtM()).violations(codes))
                .anyMatch(v -> v.contains("짝"));
    }

    @Test
    void 셔츠는_소매길이가_없으면_위반이다() {
        VariantDraft noSleeve = new VariantDraft("M", 1,
                measurements(MeasurementItem.TOTAL_LENGTH, MeasurementItem.SHOULDER, MeasurementItem.CHEST), 10);
        assertThat(draft(Category.TOP, "SHIRT", 39900, 15, noSleeve).violations(codes))
                .containsExactly("M 사이즈에 소매길이 실측값이 없습니다");
    }

    @Test
    void 베스트는_소매길이가_없어도_된다() {
        VariantDraft vest = new VariantDraft("M", 1,
                measurements(MeasurementItem.TOTAL_LENGTH, MeasurementItem.SHOULDER, MeasurementItem.CHEST), 10);
        assertThat(draft(Category.OUTER, "VEST", 59000, 0, vest).violations(codes)).isEmpty();
    }

    @Test
    void 정가와_할인율과_재고와_실측값의_범위를_검사한다() {
        Map<MeasurementItem, BigDecimal> m = measurements(MeasurementItem.TOTAL_LENGTH, MeasurementItem.SHOULDER,
                MeasurementItem.CHEST, MeasurementItem.SLEEVE);
        m.put(MeasurementItem.CHEST, BigDecimal.ZERO);
        VariantDraft bad = new VariantDraft("M", 1, m, -1);
        assertThat(draft(Category.TOP, "SHIRT", 0, 100, bad).violations(codes)).hasSize(4);
    }

    @Test
    void 사이즈_옵션이_하나_이상_있어야_한다() {
        assertThat(draft(Category.TOP, "SHIRT", 39900, 15).violations(codes))
                .containsExactly("사이즈 옵션이 하나 이상 있어야 합니다");
    }
}
