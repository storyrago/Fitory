package com.fitory.ranking.infra;

import com.fitory.ranking.domain.ViewRepository;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcViewRepository implements ViewRepository {

    private final JdbcClient jdbc;

    public JdbcViewRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void record(long memberId, long productId, LocalDate date) {
        jdbc.sql("""
                INSERT INTO member_views (member_id, product_id, view_date) VALUES (?, ?, ?)
                ON CONFLICT DO NOTHING""")
                .params(memberId, productId, date).update();
    }

    @Override
    public int deleteBefore(LocalDate date) {
        return jdbc.sql("DELETE FROM member_views WHERE view_date < ?").param(date).update();
    }
}
