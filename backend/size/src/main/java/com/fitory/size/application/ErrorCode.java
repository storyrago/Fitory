package com.fitory.size.application;

public enum ErrorCode {
    INVALID_INPUT(400, "입력값을 확인해 주세요."),
    LOGIN_REQUIRED(401, "로그인이 필요합니다."),
    PRODUCT_NOT_FOUND(404, "상품을 찾을 수 없습니다."),
    GARMENT_NOT_FOUND(404, "기준 옷을 찾을 수 없습니다."),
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
