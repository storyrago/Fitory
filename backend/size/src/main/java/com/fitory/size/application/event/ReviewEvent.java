package com.fitory.size.application.event;

/** review-events에서 받는 이벤트. */
public sealed interface ReviewEvent permits ReviewFitMarkedEvent, UnknownReviewEvent {
}
