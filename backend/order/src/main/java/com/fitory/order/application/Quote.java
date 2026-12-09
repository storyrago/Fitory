package com.fitory.order.application;

import java.util.List;

/** 현재 판매가로 다시 계산한 주문서. 주문서 화면의 금액이자 가격 변경 안내의 새 금액이다. */
public record Quote(List<QuoteLine> lines, int itemsAmount, int shippingFee, int totalAmount) {
}
