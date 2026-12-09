package com.fitory.member.application;

import java.util.List;

public class ApiException extends RuntimeException {

    private final ErrorCode code;
    private final List<FieldError> fieldErrors;

    public ApiException(ErrorCode code) {
        this(code, code.message(), List.of());
    }

    private ApiException(ErrorCode code, String message, List<FieldError> fieldErrors) {
        super(message);
        this.code = code;
        this.fieldErrors = fieldErrors;
    }

    /** 특정 입력란에 대한 오류. 화면은 그 입력란 아래에 message를 보여 준다. */
    public static ApiException field(ErrorCode code, String field, String message) {
        return new ApiException(code, message, List.of(new FieldError(field, message)));
    }

    public ErrorCode code() { return code; }
    public List<FieldError> fieldErrors() { return fieldErrors; }
}
