package com.fitory.size.infra.kafka;

import com.fitory.size.application.event.FitTargetMissingException;
import com.fitory.size.application.product.ProductNotFoundException;
import com.fitory.size.application.product.ProductUnavailableException;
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
 *   <li>깨진 JSON, product가 없다고 한 상품(404): 다시 해도 같으므로 바로 "{토픽}.DLT"로 보낸다.</li>
 *   <li>product가 응답하지 않음(연결 실패, 5xx, 형식이 어긋난 응답): DLT로 보내지 않고 product가 살아날 때까지 다시 한다.
 *       DLT로 보내면 그 주문의 기준 옷이 영영 생기지 않는다(처음 띄울 때 product 시드보다 주문 이벤트가 먼저 오는 경우 등).</li>
 *   <li>후기 핏 이벤트의 기준 옷이 아직 없음: 확정 이벤트를 기다리며 최대 30초 간격으로 10번 다시 한 뒤 DLT로 보낸다.</li>
 *   <li>그 밖의 예외(기준 옷이 없는 취소 등): 정해진 횟수만큼 다시 한 뒤 같은 키·값으로 DLT로 보낸다.</li>
 * </ul>
 * 재시도하는 동안 같은 파티션의 뒤 이벤트는 기다린다. product가 응답하지 않으면 뒤의 확정 이벤트도 어차피 실패하고,
 * 건너뛰면 같은 주문의 확정과 취소 순서가 뒤집힐 수 있기 때문이다.
 */
@Configuration
public class KafkaErrorHandlingConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaErrorHandlingConfig.class);

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> template, KafkaRetryProperties retry,
                                          UnavailableRetryProperties unavailableRetry,
                                          FitTargetRetryProperties fitTargetRetry) {
        // 파티션을 정하지 않고(-1) 보내 키로 파티션이 정해지게 한다. DLT 파티션 수가 달라도 보낼 수 있다
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
                (record, e) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, -1));
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer,
                backOff(retry.initialInterval(), retry.maxRetries()));
        handler.addNotRetryableExceptions(JacksonException.class, ProductNotFoundException.class);
        // null을 돌려주면 위의 기본 간격(정해진 횟수 뒤 DLT)을 쓴다.
        // 실패 원인이 바뀌면(예: product가 살아난 뒤 다른 예외) 횟수와 간격을 처음부터 다시 센다(Spring Kafka 기본 동작)
        handler.setBackOffFunction((record, e) -> {
            if (isProductUnavailable(e)) {
                return unavailableBackOff(unavailableRetry.initialInterval(), unavailableRetry.maxInterval());
            }
            if (hasCause(e, FitTargetMissingException.class)) {
                return cappedBackOff(fitTargetRetry.initialInterval(), fitTargetRetry.maxInterval(),
                        fitTargetRetry.maxRetries());
            }
            return null;
        });
        handler.setRetryListeners((record, e, attempt) -> {
            if (isProductUnavailable(e)) {
                log.warn("이벤트 처리 실패({}) {}번째. 키 {}: {} product가 응답할 때까지 다시 시도합니다. 다음 간격 {}ms",
                        record.topic(), attempt, record.key(), e.getMessage(),
                        unavailableInterval(unavailableRetry.initialInterval(), unavailableRetry.maxInterval(), attempt));
            } else {
                log.warn("이벤트 처리 실패({}) {}번째. 키 {}: {}", record.topic(), attempt, record.key(), e.getMessage());
            }
        });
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

    /** initialInterval부터 두 배씩 maxInterval까지 늘려 maxRetries번. 기본 설정이면 1, 2, 4, 8, 16, 30, 30, 30, 30, 30초. */
    static ExponentialBackOffWithMaxRetries cappedBackOff(Duration initialInterval, Duration maxInterval,
                                                          int maxRetries) {
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(maxRetries);
        backOff.setInitialInterval(initialInterval.toMillis());
        backOff.setMultiplier(2.0);
        backOff.setMaxInterval(maxInterval.toMillis());
        return backOff;
    }

    /** initialInterval부터 두 배씩 늘어 maxInterval에서 멈춘다. 횟수와 시간 제한이 없다. 기본 설정이면 1, 2, 4, 8, 16, 30, 30, …초. */
    static ExponentialBackOff unavailableBackOff(Duration initialInterval, Duration maxInterval) {
        ExponentialBackOff backOff = new ExponentialBackOff(initialInterval.toMillis(), 2.0);
        backOff.setMaxInterval(maxInterval.toMillis());
        backOff.setMaxElapsedTime(Long.MAX_VALUE);
        return backOff;
    }

    /** attempt번째 실패 뒤에 기다리는 시간(ms). unavailableBackOff가 주는 값과 같다. 로그에 쓴다. */
    static long unavailableInterval(Duration initialInterval, Duration maxInterval, int attempt) {
        long max = maxInterval.toMillis();
        long interval = initialInterval.toMillis();
        for (int i = 1; i < attempt && interval < max; i++) {
            interval *= 2;
        }
        return Math.min(interval, max);
    }

    /** 리스너 예외는 ListenerExecutionFailedException에 싸여 오기도 하므로 원인을 따라가며 찾는다. */
    private static boolean hasCause(Throwable e, Class<? extends Throwable> type) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (type.isInstance(t)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isProductUnavailable(Throwable e) {
        return hasCause(e, ProductUnavailableException.class);
    }
}
