package com.fitory.product.infra.kafka;

import com.fitory.product.application.event.ReviewEvent;
import com.fitory.product.application.event.ReviewStatsChangedEvent;
import com.fitory.product.application.event.UnknownReviewEvent;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 메시지 값(JSON 문자열)을 type에 따라 이벤트 record로 바꾼다. 깨진 JSON이면 JacksonException. */
@Component
public class ReviewEventParser {

    // occurredAt처럼 product가 쓰지 않는 값은 무시한다
    private final JsonMapper mapper = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public ReviewEvent parse(String payload) {
        JsonNode node = mapper.readTree(payload);
        String type = node.path("type").asString();
        return switch (type) {
            case "REVIEW_STATS_CHANGED" -> mapper.treeToValue(node, ReviewStatsChangedEvent.class);
            default -> new UnknownReviewEvent(type);
        };
    }
}
