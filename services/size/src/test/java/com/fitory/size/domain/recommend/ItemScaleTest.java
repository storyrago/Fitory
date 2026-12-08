package com.fitory.size.domain.recommend;

import static com.fitory.size.domain.MeasurementItem.CHEST;
import static com.fitory.size.domain.MeasurementItem.SHOULDER;
import static com.fitory.size.domain.MeasurementItem.SLEEVE;
import static com.fitory.size.domain.recommend.RecommendFixtures.sizes;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.MeasurementItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ItemScaleTest {

    private static ItemScale scale(double... values) {
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = "S" + i;
        }
        return ItemScale.of(CHEST, sizes(labels).item(CHEST, values).build()).orElseThrow();
    }

    @Test
    void README_예시_가슴_55_5는_L_더하기_0_2다() {
        ItemScale.Placement p = scale(50, 52.5, 55, 57.5).place(55.5);

        assertThat(p.position()).isCloseTo(2.2, within(1e-9));
        assertThat(p.step()).isCloseTo(2.5, within(1e-9));
    }

    @Test
    void 간격이_고르지_않으면_구간마다_그_칸의_길이로_잰다() {
        ItemScale s = scale(50, 52, 55, 59);

        assertThat(s.place(51).position()).isCloseTo(0.5, within(1e-9));
        assertThat(s.place(53.5).position()).isCloseTo(1.5, within(1e-9));
        assertThat(s.place(56).position()).isCloseTo(2.25, within(1e-9));
        assertThat(s.place(56).step()).isCloseTo(4.0, within(1e-9));
    }

    @Test
    void 사이즈_실측과_같으면_그_사이즈_번호다() {
        ItemScale s = scale(50, 52, 55, 59);

        assertThat(s.place(50).position()).isCloseTo(0.0, within(1e-9));
        assertThat(s.place(55).position()).isCloseTo(2.0, within(1e-9));
        assertThat(s.place(59).position()).isCloseTo(3.0, within(1e-9));
    }

    @Test
    void 끝_사이즈_밖은_끝_칸의_길이로_이어서_잰다() {
        ItemScale s = scale(50, 52, 55, 59);

        assertThat(s.place(61).position()).isCloseTo(3.5, within(1e-9));
        assertThat(s.place(61).step()).isCloseTo(4.0, within(1e-9));
        assertThat(s.place(49).position()).isCloseTo(-0.5, within(1e-9));
        assertThat(s.place(49).step()).isCloseTo(2.0, within(1e-9));
    }

    @Test
    void 한_칸_길이가_0_이하인_곳이_있는_부위는_쓰지_않는다() {
        List<SizeOption> table = sizes("S", "M", "L", "XL")
                .item(CHEST, 50, 52, 54, 56)
                .item(SHOULDER, 44, 45, 45, 46)
                .item(SLEEVE, 60, 61, 60.5, 62)
                .build();

        assertThat(ItemScale.of(CHEST, table)).isPresent();
        assertThat(ItemScale.of(SHOULDER, table)).isEmpty();
        assertThat(ItemScale.of(SLEEVE, table)).isEmpty();
    }

    @Test
    void 한_사이즈라도_값이_없는_부위는_쓰지_않는다() {
        List<SizeOption> table = List.of(
                new SizeOption(1, "M", Map.of(CHEST, new BigDecimal("52"))),
                new SizeOption(2, "L", Map.<MeasurementItem, BigDecimal>of()));

        assertThat(ItemScale.of(CHEST, table)).isEmpty();
    }
}
