package com.fitory.size.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReferenceGarmentRepository extends JpaRepository<ReferenceGarment, Long> {

    /** 이 회원의 같은 카테고리 기준 옷 전부(빼거나 취소된 것 포함). 오래 산 것부터. */
    @Query("""
            select g from ReferenceGarment g
            where g.memberId = :memberId and g.category = :category
            order by g.purchasedAt, g.id""")
    List<ReferenceGarment> findByMemberIdAndCategory(@Param("memberId") long memberId,
                                                     @Param("category") Category category);

    Optional<ReferenceGarment> findByIdAndMemberId(long id, long memberId);

    Optional<ReferenceGarment> findByOrderLineId(long orderLineId);

    boolean existsByOrderLineId(long orderLineId);
}
