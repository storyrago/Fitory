package com.fitory.review.domain;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {

    /**
     * 처음 보는 이벤트면 기록하고 1, 이미 있으면 0. 호출한 트랜잭션 안에서 기록되므로 처리가 실패해 되돌려지면 기록도 사라진다.
     * 같은 번호가 동시에 들어오면 뒤의 것은 앞 트랜잭션이 끝날 때까지 기다렸다가 0을 받는다.
     */
    @Modifying
    @Query(value = """
            INSERT INTO processed_events (event_id, processed_at) VALUES (:eventId, :at)
            ON CONFLICT (event_id) DO NOTHING""", nativeQuery = true)
    int insertIfAbsent(@Param("eventId") UUID eventId, @Param("at") Instant at);
}
