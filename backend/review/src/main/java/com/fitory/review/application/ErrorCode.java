package com.fitory.review.application;

public enum ErrorCode {
    INVALID_INPUT(400, "입력값을 확인해 주세요."),
    PHOTO_NOT_OWNED(400, "사진을 다시 올려 주세요."),
    PHOTO_NOT_UPLOADED(400, "사진을 다시 올려 주세요."),
    LOGIN_REQUIRED(401, "로그인이 필요합니다."),
    ORDER_LINE_NOT_FOUND(404, "후기를 쓸 수 있는 주문 상품이 아닙니다."),
    REVIEW_NOT_FOUND(404, "후기를 찾을 수 없습니다."),
    REVIEW_LINE_CANCELLED(409, "취소된 상품은 후기를 쓸 수 없어요."),
    REVIEW_ALREADY_EXISTS(409, "이미 이 상품의 후기를 썼어요."),
    REVIEW_HIDDEN(409, "주문이 취소된 후기는 고칠 수 없어요."),
    PHOTO_STORAGE_UNAVAILABLE(503, "잠시 후 다시 시도해 주세요."),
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
