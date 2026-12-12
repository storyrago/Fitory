package com.fitory.review.domain;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewEligibilityRepository extends JpaRepository<ReviewEligibility, Long> {

    /**
     * 행을 잠그고 읽는다. 후기 쓰기와 취소 완료 처리가 같은 줄을 동시에 다루면 한쪽이 끝날 때까지 기다린다.
     * 그래서 "남은 수량 확인 후 저장" 사이에 취소가 끼어들지 못하고, 같은 줄에 동시에 두 번 써도 뒤의 것은 409를 받는다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ReviewEligibility e where e.orderLineId = :orderLineId")
    Optional<ReviewEligibility> findForUpdate(@Param("orderLineId") long orderLineId);

    List<ReviewEligibility> findByOrderIdAndMemberIdOrderByOrderLineId(long orderId, long memberId);
}
