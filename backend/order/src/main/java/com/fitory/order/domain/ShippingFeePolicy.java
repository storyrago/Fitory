package com.fitory.order.domain;

/** 배송비를 계산하는 유일한 곳. 기준 금액 이상이면 무료, 미만이면 정액. */
public class ShippingFeePolicy {

    private final int freeThreshold;
    private final int fee;

    public ShippingFeePolicy(int freeThreshold, int fee) {
        if (freeThreshold < 0 || fee < 0) {
            throw new IllegalArgumentException("배송비 설정은 0 이상이어야 합니다: " + freeThreshold + ", " + fee);
        }
        this.freeThreshold = freeThreshold;
        this.fee = fee;
    }

    public int feeFor(int itemsAmount) {
        return itemsAmount >= freeThreshold ? 0 : fee;
    }
}
