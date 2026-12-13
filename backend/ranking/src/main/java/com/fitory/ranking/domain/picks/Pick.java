package com.fitory.ranking.domain.picks;

import com.fitory.ranking.domain.ProductStat;

/** 구역에 넣은 상품. isNew면 "새로 나왔어요" 자리다. */
public record Pick(ProductStat stat, boolean isNew) {
}
