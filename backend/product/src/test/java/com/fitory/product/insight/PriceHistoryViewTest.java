package com.fitory.product.insight;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.BusinessTime;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceHistoryViewTest {

    private static Instant at(String date, int hour) {
        return BusinessTime.startOfDay(LocalDate.parse(date)).plusSeconds(hour * 3600L);
    }

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    @Test
    void 기간을_서울_날짜로_바꾸고_판매가를_계산한다() {
        List<PricePoint> points = PriceHistoryView.of(List.of(
                new PricePeriod(at("2026-03-02", 10), at("2026-10-23", 0), 59000, 0),
                new PricePeriod(at("2026-10-23", 0), null, 59000, 30)));

        assertThat(points).containsExactly(
                new PricePoint(d("2026-03-02"), d("2026-10-23"), 59000, 0, 59000),
                new PricePoint(d("2026-10-23"), null, 59000, 30, 41300));
    }

    @Test
    void 하루_안에_끝난_가격은_빼고_이웃한_같은_가격은_합친다() {
        List<PricePoint> points = PriceHistoryView.of(List.of(
                new PricePeriod(at("2026-03-02", 10), at("2026-05-01", 9), 59000, 0),
                new PricePeriod(at("2026-05-01", 9), at("2026-05-01", 15), 59000, 10),
                new PricePeriod(at("2026-05-01", 15), at("2026-06-01", 0), 59000, 0),
                new PricePeriod(at("2026-06-01", 0), null, 59000, 20)));

        assertThat(points).containsExactly(
                new PricePoint(d("2026-03-02"), d("2026-06-01"), 59000, 0, 59000),
                new PricePoint(d("2026-06-01"), null, 59000, 20, 47200));
    }

    @Test
    void 판매가는_원_미만을_버린다() {
        assertThat(PriceHistoryView.of(List.of(new PricePeriod(at("2026-03-02", 0), null, 39900, 15))).getFirst()
                .salePrice()).isEqualTo(33915);
        assertThat(PriceHistoryView.of(List.of(new PricePeriod(at("2026-03-02", 0), null, 9999, 33))).getFirst()
                .salePrice()).isEqualTo(6699);
    }
}
