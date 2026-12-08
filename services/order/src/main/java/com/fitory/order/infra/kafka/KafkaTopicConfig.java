package com.fitory.order.infra.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** 기동할 때 KafkaAdmin이 없는 토픽만 만든다. 이미 있으면 그대로 둔다. 브로커가 한 대라 복제본은 하나다. */
@Configuration
public class KafkaTopicConfig {

    @Bean
    NewTopic orderEventsTopic() {
        return TopicBuilder.name(OrderEventTopics.ORDER_EVENTS)
                .partitions(OrderEventTopics.PARTITIONS).replicas(1).build();
    }

    @Bean
    NewTopic orderEventsDltTopic() {
        return TopicBuilder.name(OrderEventTopics.ORDER_EVENTS_DLT)
                .partitions(OrderEventTopics.PARTITIONS).replicas(1).build();
    }
}
