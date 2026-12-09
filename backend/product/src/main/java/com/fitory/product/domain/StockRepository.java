package com.fitory.product.domain;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockRepository extends JpaRepository<Stock, Long> {

    /**
     * 재고 행을 잠그고 읽는다(SELECT ... FOR UPDATE). 트랜잭션이 끝날 때까지 다른 주문은 같은 행을 바꾸지 못한다.
     * 여러 행을 잠글 때 순서가 섞이면 두 주문이 서로를 기다릴 수 있으므로 번호 순으로 잠근다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.variantId in :ids order by s.variantId")
    List<Stock> lockAll(@Param("ids") Collection<Long> ids);
}
