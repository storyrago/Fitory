package com.fitory.product.api;

import com.fitory.product.application.FieldError;
import java.util.List;

public record ErrorResponse(String code, String message, List<FieldError> fieldErrors) {
}
