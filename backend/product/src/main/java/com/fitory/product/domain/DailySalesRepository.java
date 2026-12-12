package com.fitory.product.domain;

import java.time.LocalDate;

/** 사이즈 옵션의 날짜별 판매 수량. 재고 차감·복구와 같은 트랜잭션에서 고친다. */
public interface DailySalesRepository {

    void add(long variantId, LocalDate date, int quantity);

    /** 0 밑으로 내려가지 않는다. 그날 기록이 없으면 아무것도 하지 않는다. */
    void subtract(long variantId, LocalDate date, int quantity);
}
