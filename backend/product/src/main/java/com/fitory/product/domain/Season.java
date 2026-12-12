package com.fitory.product.domain;

import java.time.Month;
import java.util.List;

/** 상품의 계절. 봄 3~5월, 여름 6~8월, 가을 9~11월, 겨울 12~2월. */
public enum Season {
    SPRING(Month.MARCH, Month.APRIL, Month.MAY),
    SUMMER(Month.JUNE, Month.JULY, Month.AUGUST),
    FALL(Month.SEPTEMBER, Month.OCTOBER, Month.NOVEMBER),
    WINTER(Month.DECEMBER, Month.JANUARY, Month.FEBRUARY);

    private final List<Month> months;

    Season(Month... months) {
        this.months = List.of(months);
    }

    public static Season of(Month month) {
        for (Season season : values()) {
            if (season.months.contains(month)) {
                return season;
            }
        }
        throw new IllegalArgumentException("계절이 없는 달입니다: " + month);
    }

    public Month lastMonth() {
        return months.getLast();
    }

    public Season next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
