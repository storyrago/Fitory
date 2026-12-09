package com.fitory.product.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /** 상품과 브랜드를 조인으로 한 번에 읽는다. 판매 중지 상품도 돌려준다. */
    @EntityGraph(attributePaths = "brand")
    Optional<Product> findWithBrandById(long id);
}
