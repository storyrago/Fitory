package com.fitory.product.infra.kafka;

import com.fitory.product.infra.OutboxProperties;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 아웃박스의 찜 이벤트를 wishlist-events로 보낸다. 브로커가 받았다고 답한 뒤에 published_at을 채운다(최소 한 번 전달).
 * 한 건이라도 실패하면 이번 주기를 멈춘다. 같은 상품의 뒤 이벤트가 앞 이벤트를 앞지르지 않게 하기 위해서다.
 * product는 한 대만 뜬다고 본다.
 */
@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);

    private record Pending(UUID id, long aggregateId, String type, String payload) {}

    private final JdbcClient jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final OutboxProperties props;

    public OutboxPublisher(JdbcClient jdbc, KafkaTemplate<String, String> kafka, OutboxProperties props) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.props = props;
    }

    @Scheduled(fixedDelayString = "${fitory.outbox.publish-delay}", initialDelayString = "${fitory.outbox.publish-delay}")
    void run() {
        publishPending();
    }

    /** 보낸 건수를 돌려준다. */
    public int publishPending() {
        List<Pending> events = jdbc.sql("""
                        SELECT id, aggregate_id, type, payload::text AS payload FROM product_outbox
                        WHERE published_at IS NULL ORDER BY created_at LIMIT ?""")
                .param(props.batchSize())
                .query((rs, n) -> new Pending(rs.getObject("id", UUID.class), rs.getLong("aggregate_id"),
                        rs.getString("type"), rs.getString("payload")))
                .list();
        int sent = 0;
        for (Pending event : events) {
            if (!send(event)) {
                break;
            }
            jdbc.sql("UPDATE product_outbox SET published_at = now() WHERE id = ? AND published_at IS NULL")
                    .param(event.id()).update();
            sent++;
        }
        return sent;
    }

    private boolean send(Pending event) {
        try {
            kafka.send(KafkaTopics.WISHLIST_EVENTS, String.valueOf(event.aggregateId()), event.payload())
                    .get(props.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException | RuntimeException e) {
            log.warn("찜 이벤트 {}({}, 상품 {})를 보내지 못했습니다. 다음 주기에 다시 보냅니다: {}",
                    event.id(), event.type(), event.aggregateId(), e.getMessage());
            return false;
        }
    }
}
