package com.fitory.ranking.application.event;

/** ranking이 다루지 않는 종류. 같은 토픽에 이벤트 종류가 늘어나도 받는 쪽이 멈추지 않게 한다. */
public record UnknownOrderEvent(String type) implements OrderEvent {
}
