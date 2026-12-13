package com.fitory.ranking.infra;

import com.fitory.ranking.domain.Purchase;
import com.fitory.ranking.domain.PurchaseRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPurchaseRepository implements PurchaseRepository {

    private final JdbcClient jdbc;

    public JdbcPurchaseRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean exists(long orderLineId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM member_purchases WHERE order_line_id = ?)")
                .param(orderLineId).query(Boolean.class).single();
    }

    @Override
    public void insertIfAbsent(Purchase p) {
        jdbc.sql("""
                INSERT INTO member_purchases (order_line_id, member_id, product_id, quantity, confirmed_at)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (order_line_id) DO NOTHING""")
                .params(p.orderLineId(), p.memberId(), p.productId(), p.quantity(), utc(p.confirmedAt()))
                .update();
    }

    @Override
    public boolean addCancelled(long orderLineId, int quantity) {
        return jdbc.sql("""
                UPDATE member_purchases SET cancelled_quantity = LEAST(cancelled_quantity + ?, quantity)
                WHERE order_line_id = ?""")
                .params(quantity, orderLineId).update() == 1;
    }

    @Override
    public int deleteBefore(Instant at) {
        return jdbc.sql("DELETE FROM member_purchases WHERE confirmed_at < ?").param(utc(at)).update();
    }

    @Override
    public Set<Long> activeProductIds(long memberId) {
        return new HashSet<>(jdbc.sql("""
                        SELECT DISTINCT product_id FROM member_purchases
                        WHERE member_id = ? AND cancelled_quantity < quantity""")
                .param(memberId).query(Long.class).list());
    }

    private static OffsetDateTime utc(Instant at) {
        return OffsetDateTime.ofInstant(at, ZoneOffset.UTC);
    }
}
