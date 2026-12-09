package com.fitory.member.api;

import com.fitory.member.application.FieldError;
import java.util.List;

public record ErrorResponse(String code, String message, List<FieldError> fieldErrors) {
}
