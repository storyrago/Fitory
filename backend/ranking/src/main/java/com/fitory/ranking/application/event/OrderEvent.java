package com.fitory.ranking.application.event;

/** order-events 토픽의 메시지 하나. ranking이 다루지 않는 종류는 UnknownOrderEvent다. */
public sealed interface OrderEvent permits OrderConfirmedEvent, OrderCancellationCompletedEvent, UnknownOrderEvent {
}
