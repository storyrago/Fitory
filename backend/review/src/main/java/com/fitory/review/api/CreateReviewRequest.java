package com.fitory.review.api;

import com.fitory.review.application.ReviewInput;
import com.fitory.review.domain.Fit;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** 글 길이와 사진 규칙은 설정값을 따르므로 서비스가 본다. 없는 핏 값은 본문 읽기에서 400이 된다. */
public record CreateReviewRequest(
        @NotNull(message = "주문 상품을 골라 주세요.") Long orderLineId,
        @NotNull(message = "별점을 골라 주세요.") @Min(value = 1, message = "별점은 1~5점으로 골라 주세요.")
        @Max(value = 5, message = "별점은 1~5점으로 골라 주세요.") Integer rating,
        String content,
        Fit fit,
        List<String> photoKeys) {

    ReviewInput toInput() {
        return new ReviewInput(rating, content, fit, photoKeys);
    }
}
