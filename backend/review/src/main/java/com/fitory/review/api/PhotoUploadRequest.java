package com.fitory.review.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 올릴 사진의 형식(Content-Type)과 바이트 수. 형식·크기 규칙은 PhotoRules가 본다. */
public record PhotoUploadRequest(@NotBlank String contentType, @NotNull Long size) {
}
