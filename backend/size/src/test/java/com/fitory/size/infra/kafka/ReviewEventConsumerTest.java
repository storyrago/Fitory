package com.fitory.size.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.size.application.event.OrderEventHandlerTest;
import com.fitory.size.support.IntegrationTest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;

class ReviewEventConsumerTest extends IntegrationTest {

    /** OrderEventConsumerTest(10_000부터)와 겹치지 않게 한다. */
    private static final AtomicLong IDS = new AtomicLong(50_000);
    private static final Duration WAIT = Duration.ofSeconds(30);

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    private static long nextId() {
        return IDS.incrementAndGet();
    }

    private static String fitJson(long orderLineId, long memberId, String fit, Instant markedAt) {
        return """
                {"eventId":"%s","type":"REVIEW_FIT_MARKED","orderLineId":%d,"memberId":%d,\
                "fit":"%s","markedAt":"%s"}""".formatted(UUID.randomUUID(), orderLineId, memberId, fit, markedAt);
    }

    private void sendReview(long orderLineId, String json) throws Exception {
        kafka.send(KafkaTopics.REVIEW_EVENTS, Long.toString(orderLineId), json).get(10, TimeUnit.SECONDS);
    }

    /** 주문 줄 orderLineId로 회원 3의 기준 옷을 넣는다. */
    private void insertGarment(long orderLineId) {
        jdbc.sql("""
                INSERT INTO reference_garments (member_id, order_id, order_line_id, product_id, variant_id,
                                                brand_name, product_name, size_label, category, sub_type, fit,
                                                shoulder_type, quantity, cancelled_quantity, included, purchased_at)
                VALUES (3, ?, ?, 900, 901, '브랜드A', '반팔티', 'L', 'TOP', 'SHORT_SLEEVE_TEE', 'REGULAR', 'NORMAL', 1, 0, true, now())""")
                .params(orderLineId, orderLineId).update();
    }

    private void markOnMyPage(long orderLineId, String fit, Instant at) {
        jdbc.sql("UPDATE reference_garments SET fit_feedback = ?, fit_feedback_at = ? WHERE order_line_id = ?")
                .params(fit, Timestamp.from(at), orderLineId).update();
    }

    private String fitOf(long orderLineId) {
        return jdbc.sql("SELECT fit_feedback FROM reference_garments WHERE order_line_id = ?").param(orderLineId)
                .query(String.class).optional().orElse(null);
    }

    private boolean deadLetterArrives(String key, Duration within) {
        try (Consumer<String, String> consumer = consumerFactory.createConsumer("test-dlt-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of(KafkaTopics.REVIEW_EVENTS_DLT));
            long deadline = System.nanoTime() + within.toNanos();
            while (System.nanoTime() < deadline) {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(200))) {
                    if (key.equals(r.key())) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    @Test
    void 후기에서_고른_핏이_기준_옷에_표시된다() throws Exception {
        long line = nextId();
        insertGarment(line);

        sendReview(line, fitJson(line, 3, "TIGHT", Instant.now()));

        await().atMost(WAIT).until(() -> "TIGHT".equals(fitOf(line)));
    }

    @Test
    void 마이페이지에서_더_늦게_표시했으면_후기_이벤트를_무시한다() throws Exception {
        long line = nextId();
        insertGarment(line);
        Instant reviewAt = Instant.parse("2026-12-11T10:00:00Z");
        markOnMyPage(line, "GOOD", reviewAt.plusSeconds(60));
        long marker = nextId();
        insertGarment(marker);

        sendReview(line, fitJson(line, 3, "LOOSE", reviewAt));
        // 같은 파티션 순서를 기대할 수 없으므로 표시용 이벤트가 처리된 것을 확인하고 조금 더 기다린다
        sendReview(marker, fitJson(marker, 3, "LOOSE", Instant.now()));
        await().atMost(WAIT).until(() -> "LOOSE".equals(fitOf(marker)));
        await().during(Duration.ofSeconds(1)).atMost(Duration.ofSeconds(2)).until(() -> "GOOD".equals(fitOf(line)));
    }

    @Test
    void 남의_기준_옷은_바꾸지_않고_DLT로_보내지_않는다() throws Exception {
        long line = nextId();
        insertGarment(line);

        sendReview(line, fitJson(line, 4, "TIGHT", Instant.now()));

        assertThat(deadLetterArrives(Long.toString(line), Duration.ofSeconds(5))).isFalse();
        assertThat(fitOf(line)).isNull();
    }

    @Test
    void 기준_옷이_아직_없으면_확정_이벤트가_만들_때까지_다시_한다() throws Exception {
        products.put(OrderEventHandlerTest.tee(45));
        long orderId = nextId();
        long line = nextId();

        sendReview(line, fitJson(line, 3, "GOOD", Instant.now()));
        Thread.sleep(300);
        kafka.send(KafkaTopics.ORDER_EVENTS, Long.toString(orderId), """
                {"eventId":"%s","type":"ORDER_CONFIRMED","orderId":%d,"memberId":3,\
                "confirmedAt":"2026-12-08T10:00:00Z","lines":[{"orderLineId":%d,"variantId":45,"quantity":1}]}"""
                .formatted(UUID.randomUUID(), orderId, line)).get(10, TimeUnit.SECONDS);

        await().atMost(WAIT).until(() -> "GOOD".equals(fitOf(line)));
        assertThat(deadLetterArrives(Long.toString(line), Duration.ofSeconds(1))).isFalse();
    }

    @Test
    void 기준_옷이_끝내_없으면_열_번_뒤_DLT로_간다() throws Exception {
        long line = nextId();

        sendReview(line, fitJson(line, 3, "GOOD", Instant.now()));

        assertThat(deadLetterArrives(Long.toString(line), WAIT)).isTrue();
    }
}
