package com.fitory.review.api;

import com.fitory.review.application.ReviewInput;
import com.fitory.review.domain.Fit;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** 전체를 바꾼다. photoKeys에 없는 기존 사진은 떨어진다. */
public record UpdateReviewRequest(
        @NotNull(message = "별점을 골라 주세요.") @Min(value = 1, message = "별점은 1~5점으로 골라 주세요.")
        @Max(value = 5, message = "별점은 1~5점으로 골라 주세요.") Integer rating,
        String content,
        Fit fit,
        List<String> photoKeys) {

    ReviewInput toInput() {
        return new ReviewInput(rating, content, fit, photoKeys);
    }
}
