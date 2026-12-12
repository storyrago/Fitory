package com.fitory.product.insight;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.Season;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SeasonCalendarTest {

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    @Test
    void 날짜가_속한_계절의_마지막_날() {
        assertThat(SeasonCalendar.endOfSeason(d("2026-12-12"))).isEqualTo(d("2027-02-28"));
        assertThat(SeasonCalendar.endOfSeason(d("2027-01-10"))).isEqualTo(d("2027-02-28"));
        assertThat(SeasonCalendar.endOfSeason(d("2026-10-01"))).isEqualTo(d("2026-11-30"));
        assertThat(SeasonCalendar.endOfSeason(d("2026-08-31"))).isEqualTo(d("2026-08-31"));
    }

    @Test
    void 윤년의_겨울은_2월_29일에_끝난다() {
        assertThat(SeasonCalendar.endOfSeason(d("2027-12-01"))).isEqualTo(d("2028-02-29"));
    }

    @Test
    void 오늘보다_앞서_끝난_가장_최근의_계절_끝() {
        assertThat(SeasonCalendar.lastEndBefore(Season.SUMMER, d("2026-12-12"))).isEqualTo(d("2026-08-31"));
        assertThat(SeasonCalendar.lastEndBefore(Season.WINTER, d("2026-12-12"))).isEqualTo(d("2026-02-28"));
        assertThat(SeasonCalendar.lastEndBefore(Season.FALL, d("2026-12-01"))).isEqualTo(d("2026-11-30"));
        // 8월 31일에는 여름이 아직 끝나지 않았다
        assertThat(SeasonCalendar.lastEndBefore(Season.SUMMER, d("2026-08-31"))).isEqualTo(d("2025-08-31"));
    }
}
