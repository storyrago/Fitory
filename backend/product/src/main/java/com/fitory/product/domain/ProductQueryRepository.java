package com.fitory.product.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** 판매 중(ON_SALE)인 상품 목록을 읽는다. subType이 null이면 조건에서 뺀다. */
public interface ProductQueryRepository {

    long count(Category category, String subType);

    List<ProductSummary> findPage(Category category, String subType, ProductSort sort, int limit, long offset);

    /** 판매 중인 상품만, 번호순. 없는 번호는 빠진다. */
    List<ProductSummary> findOnSaleByIds(Collection<Long> ids);

    /** 판매 중인 상품 전체, 번호순. 판매량은 from부터 to까지(둘 다 포함)의 합이다. */
    List<ProductSalesStat> findOnSaleStats(LocalDate from, LocalDate to);
}
