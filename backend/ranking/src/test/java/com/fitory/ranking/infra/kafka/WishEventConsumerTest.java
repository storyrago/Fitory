package com.fitory.ranking.infra.kafka;

import static org.awaitility.Awaitility.await;

import com.fitory.ranking.support.IntegrationTest;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

class WishEventConsumerTest extends IntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(30);

    @Autowired
    KafkaTemplate<String, String> kafka;

    /** 토픽은 테스트 사이에 비우지 않으므로 회원 번호가 겹치지 않게 한다. */
    private static long seq = System.nanoTime() % 1_000_000_000L;

    private void send(String type, long memberId, long productId, String occurredAt) throws Exception {
        String json = """
                {"eventId":"%s","type":"%s","occurredAt":"%s","memberId":%d,"productId":%d}"""
                .formatted(UUID.randomUUID(), type, occurredAt, memberId, productId);
        kafka.send(KafkaTopics.WISHLIST_EVENTS, Long.toString(productId), json).get(10, TimeUnit.SECONDS);
    }

    private Boolean wished(long memberId) {
        return jdbc.sql("SELECT wished FROM member_wishes WHERE member_id = ? AND product_id = 75")
                .param(memberId).query(Boolean.class).optional().orElse(null);
    }

    @Test
    void 찜하고_풀면_찜_상태가_남는다() throws Exception {
        long memberId = ++seq;

        send("WISH_ADDED", memberId, 75, "2026-12-15T01:00:00Z");
        await().atMost(WAIT).until(() -> Boolean.TRUE.equals(wished(memberId)));

        send("WISH_REMOVED", memberId, 75, "2026-12-15T01:00:05.123456Z");
        await().atMost(WAIT).until(() -> Boolean.FALSE.equals(wished(memberId)));
    }

    @Test
    void 모르는_종류는_넘기고_다음_이벤트를_처리한다() throws Exception {
        long memberId = ++seq;

        send("WISH_EXPIRED", memberId, 75, "2026-12-15T01:00:00Z");
        send("WISH_ADDED", memberId, 75, "2026-12-15T01:00:01Z");

        await().atMost(WAIT).until(() -> Boolean.TRUE.equals(wished(memberId)));
    }
}
