package com.fitory.product.insight;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fitory.product.domain.Season;
import java.util.List;

/** 할인 사유로 보이는 점 하나와 그 근거 수치. JSON에서는 kind로 종류를 구분한다. */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
@JsonSubTypes({
        @JsonSubTypes.Type(value = DiscountReason.OffSeason.class, name = "OFF_SEASON"),
        @JsonSubTypes.Type(value = DiscountReason.Overstock.class, name = "OVERSTOCK"),
        @JsonSubTypes.Type(value = DiscountReason.BrokenSizes.class, name = "BROKEN_SIZES"),
        @JsonSubTypes.Type(value = DiscountReason.LongDiscount.class, name = "LONG_DISCOUNT")})
public sealed interface DiscountReason {

    /** 상품의 계절이 지났다. */
    record OffSeason(List<Season> productSeasons, Season currentSeason) implements DiscountReason {}

    /**
     * 재고가 판매 속도에 비해 많다. daysOfSupply는 판매 집계 기간에 판 것이 없으면 null이다.
     * compareSeason은 비교 일수를 계절 끝에서 잰 경우의 마지막 계절이고, 기본 비교 일수를 쓰면 null이다.
     */
    record Overstock(int stock, int sold30Days, Integer daysOfSupply, int compareDays, Season compareSeason)
            implements DiscountReason {}

    /** 가운데 사이즈가 빠졌다. 두 목록 모두 사이즈 순서다. */
    record BrokenSizes(List<String> soldOut, List<String> available) implements DiscountReason {}

    /** windowDays일 중 정가로 판 날이 fullPriceDays일이다. */
    record LongDiscount(int windowDays, int fullPriceDays) implements DiscountReason {}
}
