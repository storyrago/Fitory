package com.fitory.order.domain;

import java.util.List;

/** 주문 금액 세 가지를 계산하는 유일한 곳. 주문서 계산과 주문 생성이 같이 쓴다. */
public record OrderAmounts(int itemsAmount, int shippingFee, int totalAmount) {

    public static OrderAmounts of(List<Integer> lineAmounts, ShippingFeePolicy shipping) {
        int items = lineAmounts.stream().mapToInt(Integer::intValue).sum();
        int fee = shipping.feeFor(items);
        return new OrderAmounts(items, fee, items + fee);
    }
}
