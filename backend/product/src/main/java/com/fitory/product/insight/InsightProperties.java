package com.fitory.product.insight;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 할인 사유 기준값. 출처 등급은 README의 "할인 사유"에 있다.
 * 상시 할인만 규정에서 온 숫자(미국 매사추세츠 940 CMR 6.05의 안전항 중 하나, EU 98/6/EC 6a조를 거꾸로 적용)이고
 * 나머지는 가설값이다.
 */
@ConfigurationProperties("fitory.insight")
public record InsightProperties(LongDiscount longDiscount, Overstock overstock, BrokenSizes brokenSizes) {

    /** 최근 windowDays일(이력이 짧으면 그만큼) 중 정가일이 fullPriceDays일 비율보다 적으면 상시 할인. */
    public record LongDiscount(int windowDays, int fullPriceDays, int minHistoryDays) {}

    /** 출시 minAgeDays일 이상, 재고 minStock벌 이상이고 판매 속도로 비교 일수 안에 다 팔지 못하면 재고 정리. */
    public record Overstock(int salesWindowDays, int minAgeDays, int minStock, int defaultCompareDays) {}

    /** FREE를 뺀 사이즈가 minSizes개 이상일 때만 사이즈 빠짐을 본다. */
    public record BrokenSizes(int minSizes) {}
}
