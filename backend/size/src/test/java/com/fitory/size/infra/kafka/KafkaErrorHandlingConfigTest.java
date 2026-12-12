package com.fitory.size.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.backoff.BackOffExecution;

class KafkaErrorHandlingConfigTest {

    @Test
    void 재시도_간격은_1초부터_두_배씩_세_번이고_그다음은_멈춘다() {
        BackOffExecution execution = KafkaErrorHandlingConfig.backOff(Duration.ofSeconds(1), 3).start();

        assertThat(execution.nextBackOff()).isEqualTo(1000L);
        assertThat(execution.nextBackOff()).isEqualTo(2000L);
        assertThat(execution.nextBackOff()).isEqualTo(4000L);
        assertThat(execution.nextBackOff()).isEqualTo(BackOffExecution.STOP);
    }

    @Test
    void 설정_파일의_기본값은_1초와_3번이다() throws Exception {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"));

        KafkaRetryProperties retry = new Binder(ConfigurationPropertySources.from(sources))
                .bind("fitory.kafka.retry", KafkaRetryProperties.class).get();

        assertThat(retry.initialInterval()).isEqualTo(Duration.ofSeconds(1));
        assertThat(retry.maxRetries()).isEqualTo(3);
    }

    @Test
    void product_장애_재시도_간격은_1초부터_두_배씩_30초까지_늘고_멈추지_않는다() {
        BackOffExecution execution = KafkaErrorHandlingConfig
                .unavailableBackOff(Duration.ofSeconds(1), Duration.ofSeconds(30)).start();

        assertThat(execution.nextBackOff()).isEqualTo(1000L);
        assertThat(execution.nextBackOff()).isEqualTo(2000L);
        assertThat(execution.nextBackOff()).isEqualTo(4000L);
        assertThat(execution.nextBackOff()).isEqualTo(8000L);
        assertThat(execution.nextBackOff()).isEqualTo(16000L);
        for (int i = 0; i < 1000; i++) {
            assertThat(execution.nextBackOff()).isEqualTo(30000L);
        }
    }

    @Test
    void 다음_간격은_실패_횟수로_계산한_값과_같다() {
        Duration initial = Duration.ofSeconds(1);
        Duration max = Duration.ofSeconds(30);
        BackOffExecution execution = KafkaErrorHandlingConfig.unavailableBackOff(initial, max).start();

        for (int attempt = 1; attempt <= 80; attempt++) {
            assertThat(KafkaErrorHandlingConfig.unavailableInterval(initial, max, attempt))
                    .isEqualTo(execution.nextBackOff());
        }
    }

    @Test
    void 설정_파일의_product_장애_재시도_기본값은_1초와_30초다() throws Exception {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"));

        UnavailableRetryProperties retry = new Binder(ConfigurationPropertySources.from(sources))
                .bind("size.events.unavailable-retry", UnavailableRetryProperties.class).get();

        assertThat(retry.initialInterval()).isEqualTo(Duration.ofSeconds(1));
        assertThat(retry.maxInterval()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void product_장애_재시도_간격은_0보다_크고_최대가_처음보다_작지_않고_폴링_한도보다_짧다() {
        assertThatThrownBy(() -> new UnavailableRetryProperties(Duration.ZERO, Duration.ofSeconds(30)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UnavailableRetryProperties(Duration.ofSeconds(2), Duration.ofSeconds(1)))
                .isInstanceOf(IllegalArgumentException.class);
        // 재시도 사이에 리스너 스레드가 poll을 못 하므로 max.poll.interval.ms(기본 5분)보다 충분히 짧아야 한다
        assertThatThrownBy(() -> new UnavailableRetryProperties(Duration.ofSeconds(1), Duration.ofMinutes(5)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 간격은_0보다_크고_횟수는_음수가_아니다() {
        assertThatThrownBy(() -> new KafkaRetryProperties(Duration.ZERO, 3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new KafkaRetryProperties(Duration.ofSeconds(1), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 기준_옷_대기_재시도는_30초까지_늘며_열_번_뒤_멈춘다() {
        BackOffExecution execution = KafkaErrorHandlingConfig
                .cappedBackOff(Duration.ofSeconds(1), Duration.ofSeconds(30), 10).start();

        List<Long> intervals = new java.util.ArrayList<>();
        for (int i = 0; i < 10; i++) {
            intervals.add(execution.nextBackOff());
        }

        assertThat(intervals).containsExactly(1000L, 2000L, 4000L, 8000L, 16000L, 30000L, 30000L, 30000L, 30000L, 30000L);
        assertThat(execution.nextBackOff()).isEqualTo(BackOffExecution.STOP);
    }

    @Test
    void 설정_파일의_기준_옷_대기_재시도는_1초_30초_10번이다() throws Exception {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"));

        FitTargetRetryProperties retry = new Binder(ConfigurationPropertySources.from(sources))
                .bind("size.events.fit-target-retry", FitTargetRetryProperties.class).get();

        assertThat(retry).isEqualTo(new FitTargetRetryProperties(Duration.ofSeconds(1), Duration.ofSeconds(30), 10));
    }
}
