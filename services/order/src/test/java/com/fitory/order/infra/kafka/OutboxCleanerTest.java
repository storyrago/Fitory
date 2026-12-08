package com.fitory.order.infra.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.order.support.IntegrationTest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** 설계서 4.3. 발행한 지 7일이 지난 행만 지운다. 보내지 못한 행은 오래돼도 남긴다. */
class OutboxCleanerTest extends IntegrationTest {

    @Autowired
    OutboxCleaner cleaner;

    private UUID published(Duration ago) {
        UUID id = UUID.randomUUID();
        Instant at = Instant.now().minus(ago);
        jdbc.sql("""
                INSERT INTO order_outbox (id, aggregate_id, type, payload, created_at, published_at)
                VALUES (?, 1, 'ORDER_CONFIRMED', '{}'::jsonb, ?, ?)""")
                .params(id, Timestamp.from(at), Timestamp.from(at)).update();
        return id;
    }

    private UUID unpublished(Duration ago) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO order_outbox (id, aggregate_id, type, payload, created_at)
                VALUES (?, 1, 'ORDER_CONFIRMED', '{}'::jsonb, ?)""")
                .params(id, Timestamp.from(Instant.now().minus(ago))).update();
        return id;
    }

    @Test
    void C1_발행한_지_7일이_지난_행만_지운다() {
        UUID old = published(Duration.ofDays(8));
        UUID recent = published(Duration.ofDays(6));
        UUID stuck = unpublished(Duration.ofDays(30));

        int deleted = cleaner.deletePublished();

        assertThat(deleted).isEqualTo(1);
        assertThat(jdbc.sql("SELECT id FROM order_outbox").query(UUID.class).list())
                .containsExactlyInAnyOrder(recent, stuck)
                .doesNotContain(old);
    }
}
