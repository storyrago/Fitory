package com.fitory.product.application;

public enum ErrorCode {
    INVALID_INPUT(400, "입력값을 확인해 주세요."),
    PRODUCT_NOT_ON_SALE(400, "판매하지 않는 상품은 찜할 수 없습니다."),
    LOGIN_REQUIRED(401, "로그인이 필요합니다."),
    NOT_FOUND(404, "찾을 수 없습니다."),
    PRODUCT_NOT_FOUND(404, "상품을 찾을 수 없습니다."),
    BRAND_NOT_FOUND(404, "브랜드를 찾을 수 없습니다."),
    REINDEX_RUNNING(409, "이미 재색인하고 있습니다.");

    private final int status;
    private final String message;

    ErrorCode(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public int status() { return status; }
    public String message() { return message; }
}
