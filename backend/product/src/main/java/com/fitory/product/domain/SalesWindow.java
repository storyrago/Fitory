package com.fitory.product.domain;

import java.time.LocalDate;

/** 판매량을 세는 기간. 오늘을 포함한 최근 30일이다. 판매량순 정렬과 ranking 통계가 같은 기간을 쓴다. */
public final class SalesWindow {

    public static final int DAYS = 30;

    private SalesWindow() {}

    /** 기간의 첫날. 마지막 날은 오늘이다. */
    public static LocalDate from(LocalDate today) {
        return today.minusDays(DAYS - 1);
    }
}
