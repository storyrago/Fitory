package com.fitory.order.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByMemberIdOrderByCreatedAtDescIdDesc(long memberId);

    Optional<CartItem> findByIdAndMemberId(long id, long memberId);

    Optional<CartItem> findByMemberIdAndVariantId(long memberId, long variantId);

    long countByMemberId(long memberId);

    /** 주문이 확정되면 주문한 옵션을 장바구니에서 지운다. */
    @Modifying
    @Query("delete from CartItem c where c.memberId = :memberId and c.variantId in :variantIds")
    int deleteOrdered(@Param("memberId") long memberId, @Param("variantIds") Collection<Long> variantIds);
}
