package com.fitory.product.insight;

import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.Season;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * 할인 사유 계산에 필요한 상품 상태를 한곳에 모은 것.
 * sizes는 사이즈 순서(sort_order)대로, recentSales는 오늘까지 판매 집계 기간의 판매량 합, history는 시작 시각 순서다.
 */
public record ProductInsightSnapshot(ProductStatus status, int discountRate, LocalDate launchDate, Set<Season> seasons,
                                     List<SizeStock> sizes, int recentSales, List<PricePeriod> history) {

    public record SizeStock(String label, int quantity) {}
}
