package com.fitory.order.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByRequestId(UUID requestId);

    /** 주문과 품목을 한 번에 읽는다. 트랜잭션 밖에서 품목을 써도 된다. */
    @EntityGraph(attributePaths = "lines")
    Optional<Order> findWithLinesById(long id);

    @EntityGraph(attributePaths = "lines")
    Optional<Order> findWithLinesByIdAndMemberId(long id, long memberId);

    /**
     * 주문 행을 잠그고 읽는다. 취소 건과 품목의 취소 수량을 바꾸는 트랜잭션은 모두 이것을 먼저 부른다.
     * 품목을 함께 읽으면 PostgreSQL이 외부 조인에 FOR UPDATE를 걸지 못하므로 품목은 지연 로딩한다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findForUpdate(@Param("id") long id);

    @EntityGraph(attributePaths = "lines")
    List<Order> findWithLinesByIdIn(Collection<Long> ids);

    Page<Order> findByMemberIdOrderByCreatedAtDescIdDesc(long memberId, Pageable pageable);

    /** 워크플로를 시작하지 못한 채 before보다 오래된 처리 중 주문. */
    @Query("""
            select o.id from Order o
            where o.workflowStarted = false
              and o.status = com.fitory.order.domain.OrderStatus.PROCESSING
              and o.createdAt < :before
            order by o.createdAt""")
    List<Long> findWorkflowNotStarted(@Param("before") Instant before, Limit limit);

    @Modifying
    @Query("update Order o set o.workflowStarted = true, o.updatedAt = :now where o.id = :id")
    int markWorkflowStarted(@Param("id") long id, @Param("now") Instant now);
}
