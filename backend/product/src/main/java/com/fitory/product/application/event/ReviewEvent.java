package com.fitory.product.application.event;

/** review-events에서 받은 이벤트. product가 다루는 것은 합계 이벤트뿐이다. */
public sealed interface ReviewEvent permits ReviewStatsChangedEvent, UnknownReviewEvent {
}
