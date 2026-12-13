package com.fitory.ranking.domain;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** 날짜를 자르는 기준 시간대. product의 판매량 날짜와 같은 기준이다. */
public final class BusinessTime {

    public static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    private BusinessTime() {}

    public static LocalDate today(Clock clock) {
        return LocalDate.ofInstant(clock.instant(), ZONE);
    }

    public static Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant();
    }
}
