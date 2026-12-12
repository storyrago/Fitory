package com.fitory.size.support;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:19-alpine"));
    }

    @Bean
    @ServiceConnection
    KafkaContainer kafkaContainer() {
        return new KafkaContainer(DockerImageName.parse("apache/kafka:4.4.0"));
    }

    /** 실제 환경에서는 order가 기동할 때 만든다. 테스트에는 order가 없으므로 같은 모양으로 만든다. */
    @Bean
    NewTopic orderEventsTopic() {
        return TopicBuilder.name("order-events").partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic orderEventsDltTopic() {
        return TopicBuilder.name("order-events.DLT").partitions(3).replicas(1).build();
    }

    /** 실제 환경에서는 review가 기동할 때 만든다. */
    @Bean
    NewTopic reviewEventsTopic() {
        return TopicBuilder.name("review-events").partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic reviewEventsDltTopic() {
        return TopicBuilder.name("review-events.DLT").partitions(3).replicas(1).build();
    }
}
