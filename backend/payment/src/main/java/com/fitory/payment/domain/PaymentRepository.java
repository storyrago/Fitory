package com.fitory.payment.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * 같은 주문의 기록이 없을 때만 만든다. 만들었으면 1, 이미 있으면 0.
     * 결제와 취소가 동시에 와도 기본 키가 한쪽만 통과시킨다.
     * null이 올 수 있는 값은 PostgreSQL이 타입을 알 수 있게 CAST로 감싼다.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO payments (order_id, amount, status, failure_reason, created_at, updated_at)
            VALUES (:orderId, CAST(:amount AS integer), :status, CAST(:reason AS varchar), :now, :now)
            ON CONFLICT (order_id) DO NOTHING""")
    int insertIfAbsent(@Param("orderId") long orderId, @Param("amount") Integer amount,
                       @Param("status") String status, @Param("reason") String reason, @Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.orderId = :orderId")
    Optional<Payment> findForUpdate(@Param("orderId") long orderId);
}
