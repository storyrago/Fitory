package com.fitory.ranking.infra.kafka;

import com.fitory.ranking.application.event.OrderCancellationCompletedEvent;
import com.fitory.ranking.application.event.OrderConfirmedEvent;
import com.fitory.ranking.application.event.OrderEventHandler;
import com.fitory.ranking.application.event.UnknownOrderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** order-events를 받는다. 예외가 나가면 KafkaErrorHandlingConfig의 재시도와 DLT가 맡는다. */
@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final OrderEventParser parser;
    private final OrderEventHandler handler;

    public OrderEventConsumer(OrderEventParser parser, OrderEventHandler handler) {
        this.parser = parser;
        this.handler = handler;
    }

    @KafkaListener(topics = KafkaTopics.ORDER_EVENTS, groupId = KafkaTopics.CONSUMER_GROUP)
    public void onMessage(String payload) {
        switch (parser.parse(payload)) {
            case OrderConfirmedEvent e -> handler.handle(e);
            case OrderCancellationCompletedEvent e -> handler.handle(e);
            case UnknownOrderEvent e -> log.info("ranking이 다루지 않는 주문 이벤트라 넘어갑니다: {}", e.type());
        }
    }
}
