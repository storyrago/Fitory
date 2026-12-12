package com.fitory.product.insight;

import java.time.LocalDate;

/** 그래프의 한 구간. to는 다음 가격이 시작한 날이고 그날은 포함하지 않는다. 지금 가격이면 null이다. */
public record PricePoint(LocalDate from, LocalDate to, int listPrice, int discountRate, int salePrice) {

    PricePoint withTo(LocalDate to) {
        return new PricePoint(from, to, listPrice, discountRate, salePrice);
    }
}
