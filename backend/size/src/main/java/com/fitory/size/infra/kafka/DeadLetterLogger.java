package com.fitory.size.infra.kafka;

import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

/** DLT에 들어온 이벤트를 ERROR 로그로 남긴다. 다시 처리하지 않는다. 사람이 로그를 보고 확인한다. */
@Component
public class DeadLetterLogger {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterLogger.class);

    @KafkaListener(topics = KafkaTopics.ORDER_EVENTS_DLT, groupId = KafkaTopics.DLT_CONSUMER_GROUP)
    public void onDeadLetter(ConsumerRecord<String, String> record) {
        log.error("주문 이벤트를 처리하지 못해 DLT로 보냈습니다. 사람이 확인해야 합니다. 키 {}, 원인 {}, 내용 {}",
                record.key(), header(record, KafkaHeaders.DLT_EXCEPTION_MESSAGE), record.value());
    }

    private static String header(ConsumerRecord<?, ?> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null ? "" : new String(header.value(), StandardCharsets.UTF_8);
    }
}
