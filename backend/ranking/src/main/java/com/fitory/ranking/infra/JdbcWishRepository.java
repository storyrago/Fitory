package com.fitory.ranking.infra;

import com.fitory.ranking.domain.WishRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcWishRepository implements WishRepository {

    private final JdbcClient jdbc;

    public JdbcWishRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean apply(long memberId, long productId, boolean wished, Instant at) {
        return jdbc.sql("""
                        INSERT INTO member_wishes AS w (member_id, product_id, wished, wished_at, last_event_at)
                        VALUES (:memberId, :productId, :wished, :at, :at)
                        ON CONFLICT (member_id, product_id) DO UPDATE
                        SET wished = EXCLUDED.wished,
                            wished_at = CASE WHEN EXCLUDED.wished THEN EXCLUDED.wished_at ELSE w.wished_at END,
                            last_event_at = EXCLUDED.last_event_at
                        WHERE w.last_event_at < EXCLUDED.last_event_at""")
                .param("memberId", memberId)
                .param("productId", productId)
                .param("wished", wished)
                .param("at", OffsetDateTime.ofInstant(at, ZoneOffset.UTC))
                .update() == 1;
    }

    @Override
    public int deleteBefore(Instant before) {
        return jdbc.sql("DELETE FROM member_wishes WHERE last_event_at < ?")
                .param(OffsetDateTime.ofInstant(before, ZoneOffset.UTC))
                .update();
    }
}
