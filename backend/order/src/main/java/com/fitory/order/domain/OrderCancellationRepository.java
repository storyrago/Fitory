package com.fitory.order.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderCancellationRepository extends JpaRepository<OrderCancellation, Long> {

    boolean existsByOrderIdAndStatusIn(long orderId, Collection<CancellationStatus> statuses);

    @Query("""
            select coalesce(sum(c.refundAmount), 0) from OrderCancellation c
            where c.orderId = :orderId and c.status = com.fitory.order.domain.CancellationStatus.COMPLETED""")
    long sumCompletedRefunds(@Param("orderId") long orderId);

    /** 주문 행을 먼저 잠그려고 취소 건 전체를 읽기 전에 주문 번호만 읽는다. */
    @Query("select c.orderId from OrderCancellation c where c.id = :id")
    Optional<Long> findOrderIdById(@Param("id") long id);

    @EntityGraph(attributePaths = "lines")
    Optional<OrderCancellation> findWithLinesById(long id);

    @EntityGraph(attributePaths = "lines")
    List<OrderCancellation> findByOrderIdOrderByIdDesc(long orderId);

    /** 품목은 지연 로딩이 묶어서 읽는다. 페이지 조회에 컬렉션을 함께 읽으면 메모리에서 페이지를 자른다. */
    Page<OrderCancellation> findByStatus(CancellationStatus status, Pageable pageable);

    /** 승인했는데 워크플로를 시작하지 못한 채 before보다 오래된 취소. */
    @Query("""
            select c.id from OrderCancellation c
            where c.status = com.fitory.order.domain.CancellationStatus.APPROVED
              and c.workflowStarted = false
              and c.decidedAt < :before
            order by c.decidedAt""")
    List<Long> findWorkflowNotStarted(@Param("before") Instant before, Limit limit);

    @Modifying
    @Query("update OrderCancellation c set c.workflowStarted = true, c.updatedAt = :now where c.id = :id")
    int markWorkflowStarted(@Param("id") long id, @Param("now") Instant now);
}
