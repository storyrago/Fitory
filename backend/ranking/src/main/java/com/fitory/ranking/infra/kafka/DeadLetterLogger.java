package com.fitory.ranking.infra.kafka;

import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

/**
 * DLT에 들어온 주문·찜 이벤트를 ERROR 로그로 남긴다. 다시 처리하지 않는다.
 * order-events.DLT는 size와 review도 쓴다. 보낸 소비자 그룹 헤더가 ranking-service인 것만 남긴다.
 */
@Component
public class DeadLetterLogger {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterLogger.class);

    @KafkaListener(topics = {KafkaTopics.ORDER_EVENTS_DLT, KafkaTopics.WISHLIST_EVENTS_DLT},
            groupId = KafkaTopics.DLT_CONSUMER_GROUP)
    public void onDeadLetter(ConsumerRecord<String, String> record) {
        if (!KafkaTopics.CONSUMER_GROUP.equals(header(record, KafkaHeaders.DLT_ORIGINAL_CONSUMER_GROUP))) {
            return;
        }
        log.error("이벤트를 처리하지 못해 DLT로 보냈습니다. 사람이 확인해야 합니다. 토픽 {}, 키 {}, 원인 {}, 내용 {}",
                record.topic(), record.key(), header(record, KafkaHeaders.DLT_EXCEPTION_MESSAGE), record.value());
    }

    private static String header(ConsumerRecord<?, ?> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null ? "" : new String(header.value(), StandardCharsets.UTF_8);
    }
}
