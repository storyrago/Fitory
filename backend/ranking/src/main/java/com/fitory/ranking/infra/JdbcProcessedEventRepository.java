package com.fitory.ranking.infra;

import com.fitory.ranking.domain.ProcessedEventRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcProcessedEventRepository implements ProcessedEventRepository {

    private final JdbcClient jdbc;

    public JdbcProcessedEventRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** 같은 번호가 동시에 들어오면 뒤의 것은 앞 트랜잭션이 끝날 때까지 기다렸다가 false를 받는다. */
    @Override
    public boolean insertIfAbsent(UUID eventId, Instant at) {
        return jdbc.sql("""
                INSERT INTO processed_events (event_id, processed_at) VALUES (?, ?)
                ON CONFLICT (event_id) DO NOTHING""")
                .params(eventId, OffsetDateTime.ofInstant(at, ZoneOffset.UTC)).update() == 1;
    }
}
