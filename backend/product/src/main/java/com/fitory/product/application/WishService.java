package com.fitory.product.application;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * 찜하기와 풀기. 찜 줄, 찜 수, 아웃박스가 한 트랜잭션이다. 두 번 눌러도 결과가 같다.
 * 찜 줄이 실제로 생기거나 지워졌을 때만 찜 수를 바꾸고 이벤트를 남긴다.
 */
@Service
public class WishService {

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final Clock clock;

    public WishService(JdbcClient jdbc, JsonMapper json, Clock clock) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
    }

    /** 같은 회원이 동시에 두 번 찜하면 뒤의 INSERT가 앞의 커밋을 기다렸다가 아무것도 넣지 않는다. */
    @Transactional
    public WishView wish(long memberId, long productId) {
        if (!"ON_SALE".equals(status(productId))) {
            throw new ApiException(ErrorCode.PRODUCT_NOT_ON_SALE);
        }
        int inserted = jdbc.sql("""
                        INSERT INTO wishes (member_id, product_id, created_at) VALUES (?, ?, now())
                        ON CONFLICT (member_id, product_id) DO NOTHING""")
                .params(memberId, productId)
                .update();
        if (inserted == 0) {
            return new WishView(true, wishCount(productId));
        }
        int count = jdbc.sql("UPDATE products SET wish_count = wish_count + 1 WHERE id = ? RETURNING wish_count")
                .param(productId).query(Integer.class).single();
        record(memberId, productId, "WISH_ADDED");
        return new WishView(true, count);
    }

    /** 판매가 멈춘 상품도 풀 수 있다. 찜하지 않은 상품을 풀어도 성공이다. */
    @Transactional
    public WishView unwish(long memberId, long productId) {
        status(productId);
        int deleted = jdbc.sql("DELETE FROM wishes WHERE member_id = ? AND product_id = ?")
                .params(memberId, productId)
                .update();
        if (deleted == 0) {
            return new WishView(false, wishCount(productId));
        }
        int count = jdbc.sql("UPDATE products SET wish_count = wish_count - 1 WHERE id = ? RETURNING wish_count")
                .param(productId).query(Integer.class).single();
        record(memberId, productId, "WISH_REMOVED");
        return new WishView(false, count);
    }

    private String status(long productId) {
        return jdbc.sql("SELECT status FROM products WHERE id = ?")
                .param(productId).query(String.class).optional()
                .orElseThrow(() -> new ApiException(ErrorCode.PRODUCT_NOT_FOUND));
    }

    private int wishCount(long productId) {
        return jdbc.sql("SELECT wish_count FROM products WHERE id = ?").param(productId).query(Integer.class).single();
    }

    /** 이벤트 시각은 ranking이 같은 회원·상품의 이벤트 순서를 가리는 데 쓴다. */
    private void record(long memberId, long productId, String type) {
        UUID eventId = UUID.randomUUID();
        Instant now = clock.instant();
        String payload = json.writeValueAsString(new WishEventPayload(eventId, type, now, memberId, productId));
        jdbc.sql("""
                        INSERT INTO product_outbox (id, aggregate_id, type, payload, created_at)
                        VALUES (?, ?, ?, ?::jsonb, ?)""")
                .params(eventId, productId, type, payload, OffsetDateTime.ofInstant(now, ZoneOffset.UTC))
                .update();
    }
}
