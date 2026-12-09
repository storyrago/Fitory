package com.fitory.size.domain.recommend;

import java.math.BigDecimal;

/** 표준 사이즈표 한 칸의 몸 치수 범위(cm). */
public record ChartRange(BigDecimal minCm, BigDecimal maxCm) {

    public BigDecimal middle() {
        return minCm.add(maxCm).divide(BigDecimal.TWO);
    }
}
