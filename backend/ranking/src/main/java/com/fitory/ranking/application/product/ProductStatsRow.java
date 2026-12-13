package com.fitory.ranking.application.product;

import com.fitory.ranking.domain.Category;
import java.time.LocalDate;

/** product가 준 상품 통계 한 줄. 세부 유형은 코드 표에 있는 값만 들어온다. */
public record ProductStatsRow(long productId, Category category, String subType, LocalDate launchedAt, int sales30d) {
}
