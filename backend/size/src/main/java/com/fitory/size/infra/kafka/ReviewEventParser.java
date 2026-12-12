package com.fitory.size.infra.kafka;

import com.fitory.size.application.event.ReviewEvent;
import com.fitory.size.application.event.ReviewFitMarkedEvent;
import com.fitory.size.application.event.UnknownReviewEvent;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 메시지 값(JSON 문자열)을 type에 따라 이벤트 레코드로 바꾼다. 깨진 JSON이면 JacksonException. */
@Component
public class ReviewEventParser {

    private final JsonMapper mapper = JsonMapper.builder().build();

    public ReviewEvent parse(String payload) {
        JsonNode node = mapper.readTree(payload);
        String type = node.path("type").asString();
        return switch (type) {
            case "REVIEW_FIT_MARKED" -> mapper.treeToValue(node, ReviewFitMarkedEvent.class);
            default -> new UnknownReviewEvent(type);
        };
    }
}
