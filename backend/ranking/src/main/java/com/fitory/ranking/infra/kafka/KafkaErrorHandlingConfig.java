package com.fitory.ranking.infra.kafka;

import com.fitory.ranking.application.product.ProductNotFoundException;
import com.fitory.ranking.application.product.ProductUnavailableException;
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
import org.springframework.util.backoff.ExponentialBackOff;
import tools.jackson.core.JacksonException;

/**
 * 리스너가 예외를 던졌을 때 같은 메시지를 어떻게 다시 처리할지 정한다. Spring Boot가 이 빈을 기본 리스너 컨테이너에 붙인다.
 * <ul>
 *   <li>깨진 JSON, product가 없다고 한 variant(404): 다시 해도 같으므로 바로 "{토픽}.DLT"로 보낸다.</li>
 *   <li>product가 응답하지 않음: DLT로 보내지 않고 살아날 때까지 다시 한다(size와 같다).</li>
 *   <li>그 밖의 예외(구매 기록이 없는 취소 등): 1초부터 두 배씩, 최대 30초 간격으로 10번 다시 한 뒤 DLT로 보낸다.</li>
 * </ul>
 * 재시도하는 동안 같은 파티션의 뒤 이벤트는 기다린다. 건너뛰면 같은 주문의 확정과 취소 순서가 뒤집힐 수 있다.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> template, EventRetryProperties retry,
                                          UnavailableRetryProperties unavailableRetry) {
        // 파티션을 정하지 않고(-1) 보내 키로 파티션이 정해지게 한다
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, e) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, -1));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff(retry));
        handler.addNotRetryableExceptions(JacksonException.class, ProductNotFoundException.class);
        handler.setBackOffFunction((record, e) -> isProductUnavailable(e)
                ? unavailableBackOff(unavailableRetry.initialInterval(), unavailableRetry.maxInterval())
                : null);
        handler.setRetryListeners((record, e, attempt) -> {
            if (isProductUnavailable(e)) {
                log.warn("주문 이벤트 처리 실패 {}번째. 키 {}: {} product가 응답할 때까지 다시 시도합니다",
                        attempt, record.key(), e.getMessage());
            } else {
                log.warn("주문 이벤트 처리 실패 {}번째. 키 {}: {}", attempt, record.key(), e.getMessage());
            }
        });
        return handler;
    }

    /** initialInterval부터 두 배씩, maxInterval에서 멈추며 maxRetries번. 기본 설정이면 1, 2, 4, 8, 16, 30, 30, 30, 30, 30초. */
    static ExponentialBackOffWithMaxRetries backOff(EventRetryProperties retry) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(retry.maxRetries());
        backOff.setInitialInterval(retry.initialInterval().toMillis());
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(retry.maxInterval().toMillis());
        return backOff;
    }

    /** initialInterval부터 두 배씩 늘어 maxInterval에서 멈춘다. 횟수와 시간 제한이 없다. */
    static ExponentialBackOff unavailableBackOff(Duration initialInterval, Duration maxInterval) {
        ExponentialBackOff backOff = new ExponentialBackOff(initialInterval.toMillis(), 2.0);
        backOff.setMaxInterval(maxInterval.toMillis());
        backOff.setMaxElapsedTime(Long.MAX_VALUE);
        return backOff;
    }

    /** 리스너 예외는 ListenerExecutionFailedException에 싸여 오기도 하므로 원인을 따라가며 찾는다. */
    private static boolean isProductUnavailable(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ProductUnavailableException) {
                return true;
            }
        }
        return false;
    }
}
