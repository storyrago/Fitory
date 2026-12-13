package com.fitory.ranking.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fitory.ranking.application.FieldError;
import java.util.List;

/** 1-A와 같은 공통 오류 형식. detail은 있을 때만 나온다. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String code, String message, List<FieldError> fieldErrors, Object detail) {
}
