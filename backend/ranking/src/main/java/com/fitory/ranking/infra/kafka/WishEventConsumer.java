package com.fitory.ranking.infra.kafka;

import com.fitory.ranking.application.event.WishEvent;
import com.fitory.ranking.domain.WishRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * wishlist-events를 받아 회원·상품의 찜 상태를 바꾼다. 이벤트 시각으로 순서를 가리므로 처리 기록(processed_events)을 쓰지 않는다.
 * 깨진 JSON은 KafkaErrorHandlingConfig가 바로 DLT로 보낸다.
 */
@Component
public class WishEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(WishEventConsumer.class);

    private final JsonMapper mapper = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();
    private final WishRepository wishes;

    public WishEventConsumer(WishRepository wishes) {
        this.wishes = wishes;
    }

    @KafkaListener(topics = KafkaTopics.WISHLIST_EVENTS, groupId = KafkaTopics.CONSUMER_GROUP)
    public void onMessage(String payload) {
        WishEvent event = mapper.readValue(payload, WishEvent.class);
        switch (event.type()) {
            case "WISH_ADDED" -> apply(event, true);
            case "WISH_REMOVED" -> apply(event, false);
            default -> log.info("ranking이 다루지 않는 찜 이벤트라 넘어갑니다: {}", event.type());
        }
    }

    private void apply(WishEvent event, boolean wished) {
        if (!wishes.apply(event.memberId(), event.productId(), wished, event.occurredAt())) {
            log.info("더 늦은 찜 이벤트를 이미 반영해 넘어갑니다: {}", event.eventId());
        }
    }
}
