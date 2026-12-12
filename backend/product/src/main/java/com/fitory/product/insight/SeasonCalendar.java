package com.fitory.product.insight;

import com.fitory.product.domain.Season;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;

/** 계절의 시작과 끝 날짜. 겨울은 12월에 시작해 다음 해 2월에 끝난다. */
final class SeasonCalendar {

    private SeasonCalendar() {}

    /** 날짜가 속한 계절의 마지막 날. 12월이면 다음 해 2월 말이다. */
    static LocalDate endOfSeason(LocalDate date) {
        Season season = Season.of(date.getMonth());
        int year = season == Season.WINTER && date.getMonth() == Month.DECEMBER ? date.getYear() + 1 : date.getYear();
        return YearMonth.of(year, season.lastMonth()).atEndOfMonth();
    }

    /** 그 계절이 오늘보다 앞서 끝난 가장 최근의 마지막 날. 오늘이 마지막 날이면 아직 끝나지 않은 것이다. */
    static LocalDate lastEndBefore(Season season, LocalDate today) {
        LocalDate end = YearMonth.of(today.getYear(), season.lastMonth()).atEndOfMonth();
        return end.isBefore(today) ? end : YearMonth.of(today.getYear() - 1, season.lastMonth()).atEndOfMonth();
    }
}
