package com.fitory.review.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

/**
 * 보낼 이벤트 한 건. 번호를 payload 안에도 넣어야 해서 저장하기 전에 직접 만든다.
 * 번호가 이미 있으면 Spring Data가 새 행인지 모르고 SELECT부터 하므로 Persistable로 새 행임을 알려 준다.
 */
@Entity
@Table(name = "review_outbox")
public class OutboxEvent implements Persistable<UUID> {

    @Id
    private UUID id;

    /** Kafka 키. 핏 이벤트는 주문 줄 번호, 합계 이벤트는 상품 번호다. */
    private Long aggregateId;

    @Enumerated(EnumType.STRING)
    private ReviewEventType type;

    @JdbcTypeCode(SqlTypes.JSON)
    private String payload;

    private Instant createdAt;
    private Instant publishedAt;

    @Transient
    private boolean isNew;

    protected OutboxEvent() {}

    public static OutboxEvent create(UUID id, long aggregateId, ReviewEventType type, String payload, Instant now) {
        OutboxEvent e = new OutboxEvent();
        e.id = id;
        e.aggregateId = aggregateId;
        e.type = type;
        e.payload = payload;
        e.createdAt = now;
        e.isNew = true;
        return e;
    }

    @PostPersist
    @PostLoad
    void markNotNew() {
        isNew = false;
    }

    @Override
    public boolean isNew() { return isNew; }

    @Override
    public UUID getId() { return id; }
    public Long getAggregateId() { return aggregateId; }
    public ReviewEventType getType() { return type; }
    public String getPayload() { return payload; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
}
