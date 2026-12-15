package com.fitory.product.infra.kafka;

import com.fitory.product.application.ReviewStatsCopyService;
import com.fitory.product.application.event.ReviewStatsChangedEvent;
import com.fitory.product.application.event.UnknownReviewEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** review-events를 받는다. 예외가 나가면 KafkaErrorHandlingConfig의 재시도와 DLT가 맡는다. */
@Component
public class ReviewEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReviewEventConsumer.class);

    private final ReviewEventParser parser;
    private final ReviewStatsCopyService copies;

    public ReviewEventConsumer(ReviewEventParser parser, ReviewStatsCopyService copies) {
        this.parser = parser;
        this.copies = copies;
    }

    @KafkaListener(topics = KafkaTopics.REVIEW_EVENTS, groupId = KafkaTopics.CONSUMER_GROUP)
    public void onMessage(String payload) {
        switch (parser.parse(payload)) {
            case ReviewStatsChangedEvent e -> copies.apply(e);
            case UnknownReviewEvent e -> log.debug("product가 다루지 않는 후기 이벤트라 넘어갑니다: {}", e.type());
        }
    }
}
