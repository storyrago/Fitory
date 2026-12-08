package com.fitory.order.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.fitory.order.domain.CancelReason;
import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderRepository;
import com.fitory.order.support.IntegrationTest;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 설계서 4.2, 4.3. 상태 변경과 아웃박스 기록이 한 트랜잭션이다. */
class OrderEventOutboxTest extends IntegrationTest {

    private final JsonMapper mapper = new JsonMapper();

    @Autowired
    OrderService orderService;

    @Autowired
    CancellationService cancellationService;

    @Autowired
    OrderEventOutbox outbox;

    @Autowired
    OrderRepository orders;

    @Autowired
    TransactionTemplate tx;

    private int outboxCount() {
        return jdbc.sql("SELECT count(*) FROM order_outbox").query(Integer.class).single();
    }

    private Map<String, Object> onlyRow() {
        return jdbc.sql("SELECT id, aggregate_id, type, payload::text AS payload, published_at FROM order_outbox")
                .query().singleRow();
    }

    private JsonNode json(Object text) {
        return mapper.readTree((String) text);
    }

    private static List<String> keys(JsonNode node) {
        return node.properties().stream().map(Map.Entry::getKey).toList();
    }

    /** 서비스로 신청하고 SQL로 승인 상태로 바꾼다. */
    private long approvedCancellation(long orderId, long lineId, int quantity) {
        long id = cancellationService.request(1, orderId, new CancelCommand(
                List.of(new CancelLineInput(lineId, quantity)), CancelReason.CHANGED_MIND, null)).getId();
        jdbc.sql("UPDATE order_cancellations SET status = 'APPROVED', decided_at = now() WHERE id = ?")
                .param(id).update();
        return id;
    }

    @Test
    void O1_확정하면_계약_형식의_확정_이벤트를_하나_남긴다() {
        long orderId = insertOrder(1, "PROCESSING", false, true, Instant.now(), 101, 102);
        List<Long> lineIds = lineIds(orderId);

        orderService.markConfirmed(orderId);

        Map<String, Object> row = onlyRow();
        assertThat(row.get("type")).isEqualTo("ORDER_CONFIRMED");
        assertThat(row.get("aggregate_id")).isEqualTo(orderId);
        assertThat(row.get("published_at")).isNull();

        JsonNode p = json(row.get("payload"));
        assertThat(keys(p)).containsExactlyInAnyOrder("eventId", "type", "orderId", "memberId", "confirmedAt", "lines");
        assertThat(UUID.fromString(p.get("eventId").asString())).isEqualTo(row.get("id"));
        assertThat(p.get("type").asString()).isEqualTo("ORDER_CONFIRMED");
        assertThat(p.get("orderId").asLong()).isEqualTo(orderId);
        assertThat(p.get("memberId").asLong()).isEqualTo(1);
        OffsetDateTime updatedAt = jdbc.sql("SELECT updated_at FROM orders WHERE id = ?").param(orderId)
                .query(OffsetDateTime.class).single();
        assertThat(Instant.parse(p.get("confirmedAt").asString()))
                .isCloseTo(updatedAt.toInstant(), within(1, ChronoUnit.MILLIS));

        JsonNode lines = p.get("lines");
        assertThat(lines.size()).isEqualTo(2);
        assertThat(keys(lines.get(0))).containsExactlyInAnyOrder("orderLineId", "variantId", "quantity");
        assertThat(lines.get(0).get("orderLineId").asLong()).isEqualTo(lineIds.get(0));
        assertThat(lines.get(0).get("variantId").asLong()).isEqualTo(101);
        assertThat(lines.get(0).get("quantity").asInt()).isEqualTo(1);
        assertThat(lines.get(1).get("orderLineId").asLong()).isEqualTo(lineIds.get(1));
        assertThat(lines.get(1).get("variantId").asLong()).isEqualTo(102);
    }

    @Test
    void O2_이미_확정된_주문을_다시_확정하면_이벤트를_더_남기지_않는다() {
        long orderId = insertOrder(1, "PROCESSING", false, true, Instant.now(), 101);
        orderService.markConfirmed(orderId);

        orderService.markConfirmed(orderId);

        assertThat(outboxCount()).isEqualTo(1);
    }

    @Test
    void O3_확정_트랜잭션이_되돌려지면_이벤트도_남지_않는다() {
        long orderId = insertOrder(1, "PROCESSING", false, true, Instant.now(), 101);

        tx.executeWithoutResult(status -> {
            orderService.markConfirmed(orderId);
            status.setRollbackOnly();
        });

        assertThat(outboxCount()).isZero();
        assertThat(jdbc.sql("SELECT status FROM orders WHERE id = ?").param(orderId).query(String.class).single())
                .isEqualTo("PROCESSING");
    }

    @Test
    void O4_취소가_완료되면_계약_형식의_취소_완료_이벤트를_하나_남긴다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 3));
        long lineId = lineIds(orderId).getFirst();
        long cancellationId = approvedCancellation(orderId, lineId, 1);

        cancellationService.markCompleted(cancellationId);

        Map<String, Object> row = onlyRow();
        assertThat(row.get("type")).isEqualTo("ORDER_CANCELLATION_COMPLETED");
        assertThat(row.get("aggregate_id")).isEqualTo(orderId);

        JsonNode p = json(row.get("payload"));
        assertThat(keys(p)).containsExactlyInAnyOrder("eventId", "type", "orderId", "memberId", "cancellationId", "lines");
        assertThat(UUID.fromString(p.get("eventId").asString())).isEqualTo(row.get("id"));
        assertThat(p.get("type").asString()).isEqualTo("ORDER_CANCELLATION_COMPLETED");
        assertThat(p.get("orderId").asLong()).isEqualTo(orderId);
        assertThat(p.get("memberId").asLong()).isEqualTo(1);
        assertThat(p.get("cancellationId").asLong()).isEqualTo(cancellationId);
        JsonNode lines = p.get("lines");
        assertThat(lines.size()).isEqualTo(1);
        assertThat(keys(lines.get(0))).containsExactlyInAnyOrder("orderLineId", "cancelledQuantity");
        assertThat(lines.get(0).get("orderLineId").asLong()).isEqualTo(lineId);
        assertThat(lines.get(0).get("cancelledQuantity").asInt()).isEqualTo(1);
    }

    @Test
    void O5_이미_완료된_취소를_다시_완료하면_이벤트를_더_남기지_않는다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 3));
        long cancellationId = approvedCancellation(orderId, lineIds(orderId).getFirst(), 1);
        cancellationService.markCompleted(cancellationId);

        cancellationService.markCompleted(cancellationId);

        assertThat(outboxCount()).isEqualTo(1);
    }

    @Test
    void O6_취소_완료_트랜잭션이_되돌려지면_이벤트도_남지_않는다() {
        long orderId = insertConfirmedOrder(1, new LineSpec(101, 30000, 3));
        long cancellationId = approvedCancellation(orderId, lineIds(orderId).getFirst(), 1);

        tx.executeWithoutResult(status -> {
            cancellationService.markCompleted(cancellationId);
            status.setRollbackOnly();
        });

        assertThat(outboxCount()).isZero();
        assertThat(jdbc.sql("SELECT status FROM order_cancellations WHERE id = ?").param(cancellationId)
                .query(String.class).single()).isEqualTo("APPROVED");
    }

    @Test
    void O7_트랜잭션_밖에서_이벤트를_쓰려고_하면_실패한다() {
        long orderId = insertOrder(1, "PROCESSING", false, true, Instant.now(), 101);
        Order order = orders.findWithLinesById(orderId).orElseThrow();

        assertThatThrownBy(() -> outbox.orderConfirmed(order, Instant.now()))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThat(outboxCount()).isZero();
    }
}
