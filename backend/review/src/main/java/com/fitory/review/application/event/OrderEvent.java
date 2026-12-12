package com.fitory.review.application.event;

/** order-events 토픽의 메시지 하나. review가 다루지 않는 종류는 UnknownOrderEvent다. */
public sealed interface OrderEvent permits OrderConfirmedEvent, OrderCancellationCompletedEvent, UnknownOrderEvent {
}
