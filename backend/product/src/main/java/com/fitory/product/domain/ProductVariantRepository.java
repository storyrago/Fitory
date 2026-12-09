package com.fitory.product.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    /** 사이즈 옵션과 상품, 브랜드를 조인으로 한 번에 읽는다. 이미지는 지연 로딩이 묶어서 읽는다. */
    @Query("select v from ProductVariant v join fetch v.product p join fetch p.brand where v.id in :ids")
    List<ProductVariant> findWithProductByIdIn(@Param("ids") Collection<Long> ids);

    /** 사이즈 옵션 하나와 상품, 브랜드를 조인으로 한 번에 읽는다. 실측값은 서비스의 트랜잭션 안에서 지연 로딩한다. */
    @Query("select v from ProductVariant v join fetch v.product p join fetch p.brand where v.id = :id")
    Optional<ProductVariant> findWithProductById(@Param("id") long id);
}
