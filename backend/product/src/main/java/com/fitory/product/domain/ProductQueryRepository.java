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

    /** 목록 카드. 받은 번호의 순서 그대로, 판매 중인 상품만. 없는 번호는 빠진다. */
    List<ProductListItem> findCards(List<Long> ids);

    /** 판매 중인 상품만, 번호순. 없는 번호는 빠진다. */
    List<ProductSummary> findOnSaleByIds(Collection<Long> ids);

    /** 판매 중인 상품 전체, 번호순. 판매량은 from부터 to까지(둘 다 포함)의 합이다. */
    List<ProductSalesStat> findOnSaleStats(LocalDate from, LocalDate to);

    long countWishes(long memberId);

    /** 회원이 찜한 상품. 판매가 멈춘 상품도 넣는다. 최근 찜한 순. wished는 모두 true다. */
    List<ProductListItem> findWishes(long memberId, int limit, long offset);
}
