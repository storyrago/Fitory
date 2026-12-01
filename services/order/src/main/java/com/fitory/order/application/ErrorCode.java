package com.fitory.order.application;

public enum ErrorCode {
    INVALID_INPUT(400, "입력값을 확인해 주세요."),
    CART_LIMIT_EXCEEDED(400, "장바구니에는 한 상품을 10개까지, 50개 상품까지 담을 수 있습니다."),
    LOGIN_REQUIRED(401, "로그인이 필요합니다."),
    CART_ITEM_NOT_FOUND(404, "장바구니에 없는 상품입니다."),
    ORDER_NOT_FOUND(404, "주문을 찾을 수 없습니다."),
    ADDRESS_NOT_FOUND(404, "배송지를 찾을 수 없습니다."),
    PRICE_CHANGED(409, "상품 가격이 바뀌었습니다. 바뀐 금액을 확인해 주세요."),
    PRODUCT_NOT_AVAILABLE(409, "판매하지 않는 상품이 포함되어 있습니다."),
    DEPENDENCY_UNAVAILABLE(503, "잠시 후 다시 시도해 주세요.");

    private final int status;
    private final String message;

    ErrorCode(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public int status() { return status; }
    public String message() { return message; }
}
