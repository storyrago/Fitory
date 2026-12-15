package com.fitory.review.domain;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByOrderLineId(long orderLineId);

    Optional<Review> findByOrderLineId(long orderLineId);

    /** 숨기기 전에 잠근다. 고치기·지우기와 겹치면 기다렸다가 그 결과를 보고 합계에서 뺀다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Review r where r.orderLineId = :orderLineId")
    Optional<Review> findByOrderLineIdForUpdate(@Param("orderLineId") long orderLineId);

    /**
     * 그 줄의 후기를 숨긴다. hidden 열만 바꾸고 updated_at은 그대로 둔다("수정됨"이 붙지 않게).
     * 후기를 읽어 와 엔티티로 고치면 다른 열의 옛 값까지 덮어쓰므로, 동시에 고친 내용을 지키려고 일괄 갱신을 쓴다.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Review r set r.hidden = true where r.orderLineId = :orderLineId")
    int hideByOrderLineId(@Param("orderLineId") long orderLineId);

    Optional<Review> findByIdAndMemberId(long id, long memberId);

    /** 고칠 때 잠근다. 취소 완료 처리의 숨기기(hideByOrderLineId)는 hidden 열만 바꾸므로, 겹치면 기다렸다가 고친 내용 위에 숨김만 더한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Review r where r.id = :id and r.memberId = :memberId")
    Optional<Review> findMineForUpdate(@Param("id") long id, @Param("memberId") long memberId);

    @Query(value = """
            select r from Review r where r.productId = :productId and r.hidden = false
            order by r.createdAt desc, r.id desc""",
            countQuery = "select count(r) from Review r where r.productId = :productId and r.hidden = false")
    Page<Review> findVisibleByProduct(@Param("productId") long productId, Pageable pageable);

    @Query(value = "select r from Review r where r.memberId = :memberId order by r.createdAt desc, r.id desc",
            countQuery = "select count(r) from Review r where r.memberId = :memberId")
    Page<Review> findByMember(@Param("memberId") long memberId, Pageable pageable);

    List<Review> findByOrderLineIdIn(Collection<Long> orderLineIds);

    /** 숨기지 않은 후기의 개수, 별점 평균, 핏별 개수. 핏을 고르지 않은 후기는 핏 수에 들어가지 않는다. */
    @Query(nativeQuery = true, value = """
            SELECT count(*) AS count, avg(rating)::float8 AS average,
                   count(*) FILTER (WHERE fit = 'LOOSE') AS loose,
                   count(*) FILTER (WHERE fit = 'GOOD') AS good,
                   count(*) FILTER (WHERE fit = 'TIGHT') AS tight
            FROM reviews WHERE product_id = :productId AND NOT hidden""")
    ReviewSummaryRow summarize(@Param("productId") long productId);
}
