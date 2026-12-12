package com.fitory.size.infra.kafka;

import com.fitory.size.application.event.ReviewEventHandler;
import com.fitory.size.application.event.ReviewFitMarkedEvent;
import com.fitory.size.application.event.UnknownReviewEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** review-events를 받는다. 예외가 나가면 KafkaErrorHandlingConfig의 재시도와 DLT가 맡는다. */
@Component
public class ReviewEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReviewEventConsumer.class);

    private final ReviewEventParser parser;
    private final ReviewEventHandler handler;

    public ReviewEventConsumer(ReviewEventParser parser, ReviewEventHandler handler) {
        this.parser = parser;
        this.handler = handler;
    }

    @KafkaListener(topics = KafkaTopics.REVIEW_EVENTS, groupId = KafkaTopics.CONSUMER_GROUP)
    public void onMessage(String payload) {
        switch (parser.parse(payload)) {
            case ReviewFitMarkedEvent e -> handler.handle(e);
            case UnknownReviewEvent e -> log.info("size가 다루지 않는 후기 이벤트라 넘어갑니다: {}", e.type());
        }
    }
}
