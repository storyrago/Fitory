package com.fitory.product.application;

public enum ErrorCode {
    INVALID_INPUT(400, "입력값을 확인해 주세요."),
    LOGIN_REQUIRED(401, "로그인이 필요합니다."),
    NOT_FOUND(404, "찾을 수 없습니다."),
    BRAND_NOT_FOUND(404, "브랜드를 찾을 수 없습니다.");

    private final int status;
    private final String message;

    ErrorCode(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public int status() { return status; }
    public String message() { return message; }
}
