package com.fitory.product.infra.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * 기동할 때 KafkaAdmin이 없는 토픽만 만든다. 브로커가 한 대라 복제본은 하나다.
 * wishlist-events.DLT는 ranking이 찜 이벤트를 처리하지 못했을 때 쓴다. 브로커가 토픽을 자동으로 만들지 않으므로 여기서 만든다.
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    NewTopic wishlistEventsTopic() {
        return TopicBuilder.name(KafkaTopics.WISHLIST_EVENTS).partitions(KafkaTopics.PARTITIONS).replicas(1).build();
    }

    @Bean
    NewTopic wishlistEventsDltTopic() {
        return TopicBuilder.name(KafkaTopics.WISHLIST_EVENTS_DLT).partitions(KafkaTopics.PARTITIONS).replicas(1).build();
    }
}
