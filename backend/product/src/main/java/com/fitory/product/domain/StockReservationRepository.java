package com.fitory.product.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockReservationRepository extends JpaRepository<StockReservation, Long> {

    /**
     * 같은 주문의 기록이 없을 때만 만든다. 만들었으면 1, 이미 있으면 0.
     * 같은 주문의 차감과 복구가 동시에 와도 기본 키가 한쪽만 통과시킨다. 다른 쪽은 먼저 만든 쪽이 끝날 때까지 기다린 뒤 0을 받는다.
     * 이미 읽어 둔 재고 엔티티의 변경을 잃지 않도록 영속성 컨텍스트를 비우지 않는다.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO stock_reservations (order_id, status, created_at, updated_at)
            VALUES (:orderId, :status, :now, :now)
            ON CONFLICT (order_id) DO NOTHING""")
    int insertIfAbsent(@Param("orderId") long orderId, @Param("status") String status, @Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from StockReservation r where r.orderId = :orderId")
    Optional<StockReservation> findForUpdate(@Param("orderId") long orderId);
}
