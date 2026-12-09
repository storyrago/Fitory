package com.fitory.order.domain;

/** cancelItemsAmount는 취소하는 상품 금액, refundAmount는 실제로 돌려줄 돈. */
public record RefundQuote(int cancelItemsAmount, int refundAmount, boolean shippingFeeDeducted) {
}
