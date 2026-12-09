package com.fitory.member.application;

public enum ErrorCode {
    INVALID_INPUT(400, "입력값을 확인해 주세요."),
    WRONG_CURRENT_PASSWORD(400, "현재 비밀번호가 올바르지 않습니다."),
    LOGIN_REQUIRED(401, "로그인이 필요합니다."),
    LOGIN_FAILED(401, "이메일 또는 비밀번호가 올바르지 않습니다."),
    NOT_FOUND(404, "찾을 수 없습니다."),
    EMAIL_ALREADY_EXISTS(409, "이미 가입된 이메일입니다.");

    private final int status;
    private final String message;

    ErrorCode(int status, String message) {
        this.status = status;
        this.message = message;
    }

    public int status() { return status; }
    public String message() { return message; }
}
