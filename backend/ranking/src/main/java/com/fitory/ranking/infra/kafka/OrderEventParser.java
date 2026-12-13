package com.fitory.ranking.infra.kafka;

import com.fitory.ranking.application.event.OrderCancellationCompletedEvent;
import com.fitory.ranking.application.event.OrderConfirmedEvent;
import com.fitory.ranking.application.event.OrderEvent;
import com.fitory.ranking.application.event.UnknownOrderEvent;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 메시지 값(JSON 문자열)을 type에 따라 이벤트 레코드로 바꾼다. 깨진 JSON이면 JacksonException. */
@Component
public class OrderEventParser {

    private final JsonMapper mapper = JsonMapper.builder().build();

    public OrderEvent parse(String payload) {
        JsonNode node = mapper.readTree(payload);
        String type = node.path("type").asString();
        return switch (type) {
            case "ORDER_CONFIRMED" -> mapper.treeToValue(node, OrderConfirmedEvent.class);
            case "ORDER_CANCELLATION_COMPLETED" -> mapper.treeToValue(node, OrderCancellationCompletedEvent.class);
            default -> new UnknownOrderEvent(type);
        };
    }
}
