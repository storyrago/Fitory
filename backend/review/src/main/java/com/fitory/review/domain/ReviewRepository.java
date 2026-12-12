package com.fitory.review.domain;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByOrderLineId(long orderLineId);

    Optional<Review> findByOrderLineId(long orderLineId);

    Optional<Review> findByIdAndMemberId(long id, long memberId);

    /** 고칠 때 잠근다. 취소 완료 처리가 같은 후기를 숨기는 것과 겹치면 한쪽이 기다린다. */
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
}
