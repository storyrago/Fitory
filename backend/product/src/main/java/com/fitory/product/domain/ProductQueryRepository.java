package com.fitory.product.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

/** 판매 중(ON_SALE)인 상품 목록을 읽는다. */
public interface ProductQueryRepository {

    long count(ProductFilter filter);

    /** baseline은 RATING_DESC에서만 쓴다. */
    List<ProductListItem> findPage(ProductFilter filter, ProductSort sort, RatingBaseline baseline, int limit,
                                   long offset);

    /** 판매 중인 상품만, 번호순. 없는 번호는 빠진다. */
    List<ProductSummary> findOnSaleByIds(Collection<Long> ids);

    /** 판매 중인 상품 전체, 번호순. 판매량은 from부터 to까지(둘 다 포함)의 합이다. */
    List<ProductSalesStat> findOnSaleStats(LocalDate from, LocalDate to);
}
