package com.fitory.product.application.event;

/** product가 다루지 않는 종류(핏 이벤트 등). 넘긴다. */
public record UnknownReviewEvent(String type) implements ReviewEvent {
}
