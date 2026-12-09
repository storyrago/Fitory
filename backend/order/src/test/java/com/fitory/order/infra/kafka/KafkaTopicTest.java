package com.fitory.order.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import java.util.Map;
import org.apache.kafka.clients.admin.TopicDescription;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaAdmin;

class KafkaTopicTest extends IntegrationTest {

    @Autowired
    KafkaAdmin admin;

    @Test
    void K1_기동하면_주문_이벤트_토픽과_DLT를_파티션_3개로_만든다() {
        Map<String, TopicDescription> topics = admin.describeTopics("order-events", "order-events.DLT");

        assertThat(topics.get("order-events").partitions()).hasSize(3);
        assertThat(topics.get("order-events.DLT").partitions()).hasSize(3);
    }
}
