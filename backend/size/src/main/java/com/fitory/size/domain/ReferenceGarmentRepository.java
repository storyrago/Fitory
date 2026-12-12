package com.fitory.size.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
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

    /**
     * 후기에서 고른 핏을 표시한다. 지금 표시가 없거나 더 이른 경우에만 바꾼다(늦은 쪽이 남는다).
     * 마이페이지에서 표시를 지운 경우(fit_feedback_at NULL)도 바꾼다. 바꾼 행 수를 돌려준다.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update ReferenceGarment g set g.fitFeedback = :fit, g.fitFeedbackAt = :at
            where g.orderLineId = :orderLineId and g.memberId = :memberId
              and (g.fitFeedbackAt is null or g.fitFeedbackAt < :at)""")
    int markFitFeedbackIfNewer(@Param("orderLineId") long orderLineId, @Param("memberId") long memberId,
                               @Param("fit") FitFeedback fit, @Param("at") Instant at);
}
