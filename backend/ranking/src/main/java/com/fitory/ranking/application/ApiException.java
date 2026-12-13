package com.fitory.ranking.application;

import java.util.List;

public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final List<FieldError> fieldErrors;
    private final Object detail;

    public ApiException(ErrorCode code) {
        this(code, code.message(), List.of(), null);
    }

    private ApiException(ErrorCode code, String message, List<FieldError> fieldErrors, Object detail) {
        super(message);
        this.code = code;
        this.fieldErrors = fieldErrors;
        this.detail = detail;
    }

    /** 특정 입력란에 대한 오류. 화면은 그 입력란 아래에 message를 보여 준다. */
    public static ApiException field(ErrorCode code, String field, String message) {
        return new ApiException(code, message, List.of(new FieldError(field, message)), null);
    }

    /** 화면이 다음 행동에 쓸 값을 함께 보낸다. 예: 가격이 바뀌면 새 금액. */
    public static ApiException withDetail(ErrorCode code, Object detail) {
        return new ApiException(code, code.message(), List.of(), detail);
    }

    public ErrorCode code() { return code; }
    public List<FieldError> fieldErrors() { return fieldErrors; }
    public Object detail() { return detail; }
}
