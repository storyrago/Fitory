package com.fitory.product.infra.kafka;

import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import tools.jackson.core.JacksonException;

/**
 * 리스너가 예외를 던졌을 때 같은 메시지를 어떻게 다시 처리할지 정한다. Spring Boot가 이 빈을 기본 리스너 컨테이너에 붙인다.
 * 깨진 JSON은 다시 해도 같으므로 바로 "{토픽}.DLT"로 보내고, 그 밖의 예외(DB가 잠시 응답하지 않음 등)는
 * 1초부터 두 배씩, 최대 30초 간격으로 10번 다시 한 뒤 DLT로 보낸다.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> template, EventRetryProperties retry) {
        // 파티션을 정하지 않고(-1) 보내 키로 파티션이 정해지게 한다
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, e) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, -1));
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(retry.maxRetries());
        backOff.setInitialInterval(retry.initialInterval().toMillis());
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(retry.maxInterval().toMillis());
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        handler.addNotRetryableExceptions(JacksonException.class);
        handler.setRetryListeners((record, e, attempt) ->
                log.warn("이벤트 처리 실패 {}번째. 토픽 {}, 키 {}: {}", attempt, record.topic(), record.key(), e.getMessage()));
        return handler;
    }
}
