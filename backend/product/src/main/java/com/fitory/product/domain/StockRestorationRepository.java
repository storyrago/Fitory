package com.fitory.product.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockRestorationRepository extends JpaRepository<StockRestoration, Long> {

    @Query(nativeQuery = true, value = """
            SELECT i.variant_id AS variantId, sum(i.quantity) AS quantity
            FROM stock_restoration_items i
            JOIN stock_restorations r ON r.cancellation_id = i.cancellation_id
            WHERE r.order_id = :orderId
            GROUP BY i.variant_id""")
    List<RestoredQuantity> sumByOrderId(@Param("orderId") long orderId);
}
