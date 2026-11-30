package com.fitory.product.domain;

/** 화면에 보여 줄 재고 상태. 남은 수량은 5개 이하일 때만 알려 준다. */
public record StockView(StockStatus status, Integer remaining) {

    private static final int LOW_MAX = 5;

    public static StockView of(int quantity) {
        if (quantity <= 0) {
            return new StockView(StockStatus.SOLD_OUT, null);
        }
        if (quantity <= LOW_MAX) {
            return new StockView(StockStatus.LOW, quantity);
        }
        return new StockView(StockStatus.AVAILABLE, null);
    }
}
