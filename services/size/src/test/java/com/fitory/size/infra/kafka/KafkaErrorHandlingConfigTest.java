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
    void 간격은_0보다_크고_횟수는_음수가_아니다() {
        assertThatThrownBy(() -> new KafkaRetryProperties(Duration.ZERO, 3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new KafkaRetryProperties(Duration.ofSeconds(1), -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
