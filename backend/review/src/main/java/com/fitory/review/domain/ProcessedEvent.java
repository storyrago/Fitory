package com.fitory.review.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** 처리한 Kafka 이벤트 번호. 기록은 ProcessedEventRepository.insertIfAbsent로만 한다. */
@Entity
@Table(name = "processed_events")
public class ProcessedEvent {

    @Id
    private UUID eventId;

    private Instant processedAt;

    protected ProcessedEvent() {}

    public UUID getEventId() { return eventId; }
    public Instant getProcessedAt() { return processedAt; }
}
