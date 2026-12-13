package com.fitory.ranking.domain;

import java.time.Instant;
import java.util.UUID;

public interface ProcessedEventRepository {

    /**
     * 처음 보는 이벤트면 기록하고 true, 이미 있으면 false. 호출한 트랜잭션 안에서 기록되므로 처리가 실패해 되돌려지면 기록도 사라진다.
     */
    boolean insertIfAbsent(UUID eventId, Instant at);
}
