package com.fitory.size.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fitory.size.application.event.OrderEventHandlerTest;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ReferenceGarment;
import com.fitory.size.domain.ReferenceGarmentRepository;
import com.fitory.size.support.IntegrationTest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(OutputCaptureExtension.class)
class OrderEventConsumerTest extends IntegrationTest {

    /** 테스트끼리 같은 토픽을 쓰므로 주문 번호(키)와 줄 번호가 겹치지 않게 한다. */
    private static final AtomicLong IDS = new AtomicLong(10_000);
    private static final Duration WAIT = Duration.ofSeconds(30);

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    @Autowired
    ReferenceGarmentRepository garments;

    @Autowired
    TransactionTemplate tx;

    private record ConfirmedLine(long orderLineId, long variantId, int quantity) {}

    private static long nextId() {
        return IDS.incrementAndGet();
    }

    private static String confirmedJson(UUID eventId, long orderId, ConfirmedLine... lines) {
        String json = Arrays.stream(lines)
                .map(l -> "{\"orderLineId\":%d,\"variantId\":%d,\"quantity\":%d}"
                        .formatted(l.orderLineId(), l.variantId(), l.quantity()))
                .collect(Collectors.joining(","));
        return """
                {"eventId":"%s","type":"ORDER_CONFIRMED","orderId":%d,"memberId":3,\
                "confirmedAt":"2026-12-08T10:00:00Z","lines":[%s]}""".formatted(eventId, orderId, json);
    }

    private static String cancelledJson(UUID eventId, long orderId, long cancellationId, long orderLineId, int quantity) {
        return """
                {"eventId":"%s","type":"ORDER_CANCELLATION_COMPLETED","orderId":%d,"memberId":3,\
                "cancellationId":%d,"lines":[{"orderLineId":%d,"cancelledQuantity":%d}]}"""
                .formatted(eventId, orderId, cancellationId, orderLineId, quantity);
    }

    private void send(long orderId, String json) throws Exception {
        kafka.send(KafkaTopics.ORDER_EVENTS, Long.toString(orderId), json).get(10, TimeUnit.SECONDS);
    }

    private long processedCount(UUID eventId) {
        return jdbc.sql("SELECT count(*) FROM processed_events WHERE event_id = ?").param(eventId)
                .query(Long.class).single();
    }

    private void awaitProcessed(UUID eventId) {
        await().atMost(WAIT).until(() -> processedCount(eventId) == 1);
    }

    /** DLT를 처음부터 읽어 이 키의 메시지가 올 때까지 기다린다. */
    private ConsumerRecord<String, String> awaitDeadLetter(String key) {
        try (Consumer<String, String> consumer = consumerFactory.createConsumer("test-dlt-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of(KafkaTopics.ORDER_EVENTS_DLT));
            List<ConsumerRecord<String, String>> found = new ArrayList<>();
            await().atMost(WAIT).pollInSameThread().until(() -> {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                    if (key.equals(r.key())) {
                        found.add(r);
                    }
                }
                return !found.isEmpty();
            });
            return found.getFirst();
        }
    }

    /** DeadLetterLogger의 ERROR 한 줄에 이 키가 들어 있는지 본다. 줄 하나 안에서 함께 맞아야 한다. */
    private static boolean deadLetterErrorLogged(CapturedOutput output, long orderId) {
        return Pattern.compile("(?m)^.*ERROR.*DeadLetterLogger.*DLT로 보냈습니다.*키 " + orderId + ",.*$")
                .matcher(output.getAll()).find();
    }

    @Test
    void 확정_이벤트를_받으면_기준_옷과_실측이_생긴다() throws Exception {
        products.put(OrderEventHandlerTest.tee(45));
        products.put(OrderEventHandlerTest.denim(46));
        long orderId = nextId();
        long topLine = nextId();
        long bottomLine = nextId();
        UUID eventId = UUID.randomUUID();

        send(orderId, confirmedJson(eventId, orderId, new ConfirmedLine(topLine, 45, 2), new ConfirmedLine(bottomLine, 46, 1)));
        awaitProcessed(eventId);

        tx.executeWithoutResult(s -> {
            List<ReferenceGarment> tops = garments.findByMemberIdAndCategory(3, Category.TOP);
            assertThat(tops).hasSize(1);
            assertThat(tops.getFirst().getOrderLineId()).isEqualTo(topLine);
            assertThat(tops.getFirst().getQuantity()).isEqualTo(2);
            assertThat(tops.getFirst().getMeasurements().get(MeasurementItem.CHEST)).isEqualByComparingTo("55.0");

            List<ReferenceGarment> bottoms = garments.findByMemberIdAndCategory(3, Category.BOTTOM);
            assertThat(bottoms).hasSize(1);
            assertThat(bottoms.getFirst().getOrderLineId()).isEqualTo(bottomLine);
            assertThat(bottoms.getFirst().getMeasurements()).containsOnlyKeys(MeasurementItem.WAIST, MeasurementItem.THIGH);
        });
    }

    @Test
    void 같은_이벤트를_두_번_받아도_한_번만_처리된다() throws Exception {
        products.put(OrderEventHandlerTest.tee(45));
        long orderId = nextId();
        UUID eventId = UUID.randomUUID();
        String json = confirmedJson(eventId, orderId, new ConfirmedLine(nextId(), 45, 1));
        UUID markerId = UUID.randomUUID();

        send(orderId, json);
        send(orderId, json);
        // 같은 키는 같은 파티션이라 차례대로 처리된다. 표시용 이벤트가 처리됐으면 앞의 둘도 끝났다
        send(orderId, confirmedJson(markerId, orderId, new ConfirmedLine(nextId(), 45, 1)));
        awaitProcessed(markerId);

        assertThat(processedCount(eventId)).isEqualTo(1);
        assertThat(garments.count()).isEqualTo(2);
        assertThat(products.variantCalls()).isEqualTo(2);
    }

    @Test
    void 부분_취소로_남은_수량이_줄고_0이면_쓰지_않는다() throws Exception {
        products.put(OrderEventHandlerTest.tee(45));
        long orderId = nextId();
        long line = nextId();
        UUID confirmed = UUID.randomUUID();
        send(orderId, confirmedJson(confirmed, orderId, new ConfirmedLine(line, 45, 2)));
        awaitProcessed(confirmed);

        UUID firstCancel = UUID.randomUUID();
        send(orderId, cancelledJson(firstCancel, orderId, 7, line, 1));
        awaitProcessed(firstCancel);
        ReferenceGarment afterFirst = garments.findByOrderLineId(line).orElseThrow();
        assertThat(afterFirst.remainingQuantity()).isEqualTo(1);
        assertThat(afterFirst.isUsable()).isTrue();

        UUID secondCancel = UUID.randomUUID();
        send(orderId, cancelledJson(secondCancel, orderId, 8, line, 1));
        awaitProcessed(secondCancel);
        ReferenceGarment afterSecond = garments.findByOrderLineId(line).orElseThrow();
        assertThat(afterSecond.remainingQuantity()).isZero();
        assertThat(afterSecond.isUsable()).isFalse();
        tx.executeWithoutResult(s -> assertThat(garments.findByMemberIdAndCategory(3, Category.TOP)).hasSize(1));
    }

    @Test
    void product가_계속_실패하면_DLT로_가고_다음_이벤트는_처리된다(CapturedOutput output) throws Exception {
        products.down(true);
        long orderId = nextId();
        UUID eventId = UUID.randomUUID();
        String json = confirmedJson(eventId, orderId, new ConfirmedLine(nextId(), 45, 1));

        send(orderId, json);
        ConsumerRecord<String, String> dead = awaitDeadLetter(Long.toString(orderId));

        assertThat(dead.value()).isEqualTo(json);
        assertThat(products.variantCalls()).isEqualTo(4);
        assertThat(processedCount(eventId)).isZero();
        assertThat(garments.count()).isZero();
        await().atMost(WAIT).until(() -> deadLetterErrorLogged(output, orderId));

        products.down(false);
        products.put(OrderEventHandlerTest.tee(45));
        UUID next = UUID.randomUUID();
        send(orderId, confirmedJson(next, orderId, new ConfirmedLine(nextId(), 45, 1)));
        awaitProcessed(next);
        assertThat(garments.count()).isEqualTo(1);
    }

    @Test
    void 없는_상품의_확정_이벤트는_재시도하지_않고_DLT로_간다(CapturedOutput output) throws Exception {
        long orderId = nextId();
        UUID eventId = UUID.randomUUID();
        // 가짜 product에 넣지 않은 variant라 404(ProductNotFoundException)가 난다
        String json = confirmedJson(eventId, orderId, new ConfirmedLine(nextId(), 404_404, 1));

        send(orderId, json);

        assertThat(awaitDeadLetter(Long.toString(orderId)).value()).isEqualTo(json);
        await().atMost(WAIT).until(() -> deadLetterErrorLogged(output, orderId));
        assertThat(products.variantCalls()).isEqualTo(1);
        assertThat(output.getAll()).doesNotContainPattern("주문 이벤트 처리 실패 (?:[2-9]|\\d{2,})번째\\. 키 " + orderId + ":");
        assertThat(processedCount(eventId)).isZero();
        assertThat(garments.count()).isZero();
    }

    @Test
    void 기준_옷이_없는_취소_이벤트는_DLT로_간다() throws Exception {
        long orderId = nextId();
        UUID eventId = UUID.randomUUID();
        String json = cancelledJson(eventId, orderId, 9, nextId(), 1);

        send(orderId, json);

        assertThat(awaitDeadLetter(Long.toString(orderId)).value()).isEqualTo(json);
        assertThat(processedCount(eventId)).isZero();
    }

    @Test
    void 깨진_JSON은_재시도하지_않고_DLT로_간다(CapturedOutput output) throws Exception {
        long orderId = nextId();

        send(orderId, "{깨진");

        assertThat(awaitDeadLetter(Long.toString(orderId)).value()).isEqualTo("{깨진");
        await().atMost(WAIT).until(() -> deadLetterErrorLogged(output, orderId));
        // 재시도 WARN은 첫 실패에도 한 번(1번째) 남는다. 다시 시도했다면 간격(100ms) 뒤에 2번째 이상이 DLT보다 먼저 남는다
        assertThat(output.getAll()).doesNotContainPattern("주문 이벤트 처리 실패 (?:[2-9]|\\d{2,})번째\\. 키 " + orderId + ":");
        assertThat(products.variantCalls()).isZero();
    }
}
