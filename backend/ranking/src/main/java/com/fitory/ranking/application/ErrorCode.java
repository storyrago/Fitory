package com.fitory.ranking.application;

public enum ErrorCode {
    INVALID_INPUT(400, "입력값을 확인해 주세요."),
    LOGIN_REQUIRED(401, "로그인이 필요합니다."),
    /** 통계 동기화가 한 번도 성공하지 못했다. */
    RANKING_NOT_READY(503, "잠시 후 다시 시도해 주세요."),
    /** 응답에 넣을 카드를 product에서 받지 못했다. */
    PRODUCT_UNAVAILABLE(503, "잠시 후 다시 시도해 주세요.");

    private final int status;
    private final String message;

    ErrorCode(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public int status() { return status; }
    public String message() { return message; }
}
