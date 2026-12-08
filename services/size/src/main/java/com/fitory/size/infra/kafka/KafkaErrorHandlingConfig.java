package com.fitory.size.infra.kafka;

import com.fitory.size.application.product.ProductNotFoundException;
import java.time.Duration;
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
 * 리스너가 예외를 던지면 같은 메시지를 다시 처리한다. 다 실패하면 같은 키·값으로 "{토픽}.DLT"에 보낸다.
 * Spring Boot가 이 빈을 기본 리스너 컨테이너에 붙인다.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> template, KafkaRetryProperties retry) {
        // 파티션을 정하지 않고(-1) 보내 키로 파티션이 정해지게 한다. DLT 파티션 수가 달라도 보낼 수 있다
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, e) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, -1));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer,
                backOff(retry.initialInterval(), retry.maxRetries()));
        // 깨진 JSON은 다시 읽어도 깨져 있고, product가 없다고 한 상품(404)은 다시 물어도 없다. 바로 DLT로 보낸다.
        // product가 응답하지 않는 경우(ProductUnavailableException)는 곧 돌아올 수 있으므로 재시도한다
        handler.addNotRetryableExceptions(JacksonException.class, ProductNotFoundException.class);
        handler.setRetryListeners((record, e, attempt) ->
                log.warn("주문 이벤트 처리 실패 {}번째. 키 {}: {}", attempt, record.key(), e.getMessage()));
        return handler;
    }

    /** initialInterval부터 두 배씩 maxRetries번. 기본 설정이면 1초, 2초, 4초. */
    static ExponentialBackOffWithMaxRetries backOff(Duration initialInterval, int maxRetries) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(maxRetries);
        backOff.setInitialInterval(initialInterval.toMillis());
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(initialInterval.toMillis() << Math.max(maxRetries, 1));
        return backOff;
    }
}
