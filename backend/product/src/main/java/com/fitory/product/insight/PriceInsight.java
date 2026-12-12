package com.fitory.product.insight;

import java.util.List;

/** evaluated는 판매 중·할인 중·재고 있음일 때 true. false면 reasons는 비어 있고 화면은 사유 영역을 그리지 않는다. */
public record PriceInsight(boolean evaluated, List<DiscountReason> reasons, List<PricePoint> priceHistory) {
}
