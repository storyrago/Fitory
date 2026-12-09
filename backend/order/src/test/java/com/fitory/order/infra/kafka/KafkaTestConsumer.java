package com.fitory.order.infra.kafka;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;

/** 테스트에서 토픽을 처음부터 읽는다. 매번 새 소비자 그룹을 쓰므로 앞선 읽기와 상관없다. */
final class KafkaTestConsumer {

    private KafkaTestConsumer() {}

    /** 조건에 맞는 메시지를 count개 받을 때까지 최대 20초 읽는다. 더 기다리지 않고 받은 것까지 돌려준다. */
    static List<ConsumerRecord<String, String>> read(String bootstrapServers, String topic,
                                                     Predicate<ConsumerRecord<String, String>> filter, int count) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        List<ConsumerRecord<String, String>> found = new ArrayList<>();
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(config)) {
            consumer.subscribe(List.of(topic));
            while (found.size() < count && System.nanoTime() < deadline) {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                    if (filter.test(r)) {
                        found.add(r);
                    }
                }
            }
        }
        return found;
    }

    /** 조건에 맞는 메시지를 모두 읽는다. 더 오지 않는 것까지 확인할 때 쓴다. 최소 5초, 메시지가 오는 동안은 1초씩 더 읽는다. */
    static List<ConsumerRecord<String, String>> readAll(String bootstrapServers, String topic,
                                                        Predicate<ConsumerRecord<String, String>> filter) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        List<ConsumerRecord<String, String>> found = new ArrayList<>();
        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(config)) {
            consumer.subscribe(List.of(topic));
            long quietUntil = System.nanoTime() + Duration.ofSeconds(5).toNanos();
            while (System.nanoTime() < quietUntil) {
                var records = consumer.poll(Duration.ofMillis(500));
                for (ConsumerRecord<String, String> r : records) {
                    if (filter.test(r)) {
                        found.add(r);
                    }
                }
                if (!records.isEmpty()) {
                    // 아직 읽을 것이 있다. 조용해질 때까지 1초 더 기다린다
                    quietUntil = Math.max(quietUntil, System.nanoTime() + Duration.ofSeconds(1).toNanos());
                }
            }
        }
        return found;
    }
}
