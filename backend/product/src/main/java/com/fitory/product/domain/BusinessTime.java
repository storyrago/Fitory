package com.fitory.product.domain;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** 날짜를 자르는 기준 시간대. 판매량의 날짜와 할인 사유의 오늘이 같은 기준을 쓴다. */
public final class BusinessTime {

    public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    private BusinessTime() {}

    public static LocalDate date(Instant instant) {
        return LocalDate.ofInstant(instant, ZONE);
    }

    public static LocalDate today(Clock clock) {
        return date(clock.instant());
    }

    public static Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant();
    }
}
