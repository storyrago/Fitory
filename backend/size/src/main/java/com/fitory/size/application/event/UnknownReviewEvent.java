package com.fitory.size.application.event;

/** size가 다루지 않는 후기 이벤트. 받아서 넘긴다. */
public record UnknownReviewEvent(String type) implements ReviewEvent {
}
