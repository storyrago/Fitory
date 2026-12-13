package com.fitory.product.application;

import com.fitory.product.domain.Category;
import java.time.LocalDate;

/** ranking이 5분마다 받는 상품 통계. launchedAt은 등록 시각의 서울 날짜다. */
public record ProductStatView(long productId, Category category, String subType, LocalDate launchedAt, int sales30d) {
}
