package com.fitory.order.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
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
