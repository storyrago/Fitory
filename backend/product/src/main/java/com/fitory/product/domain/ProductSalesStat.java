package com.fitory.product.domain;

import java.time.Instant;

/** 판매 중인 상품 하나의 세부 유형, 등록 시각, 기간 판매량. */
public record ProductSalesStat(long productId, Category category, String subType, Instant createdAt, int sales) {
}
