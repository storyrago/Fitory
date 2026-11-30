package com.fitory.product.domain;

import java.util.List;

/** 판매 중(ON_SALE)인 상품 목록을 읽는다. subType이 null이면 조건에서 뺀다. */
public interface ProductQueryRepository {

    long count(Category category, String subType);

    List<ProductSummary> findPage(Category category, String subType, ProductSort sort, int limit, long offset);
}
