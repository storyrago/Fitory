package com.fitory.product.application;

import com.fitory.product.domain.StockReservation;
import java.util.List;

public record ReserveOutcome(boolean reserved, List<Long> shortVariantIds) {

    public static ReserveOutcome success() {
        return new ReserveOutcome(true, List.of());
    }

    public static ReserveOutcome outOfStock(List<Long> shortVariantIds) {
        return new ReserveOutcome(false, List.copyOf(shortVariantIds));
    }

    /** 이미 기록된 결과. 부족했던 옵션 번호는 저장하지 않으므로 빈 목록이다. */
    public static ReserveOutcome of(StockReservation r) {
        return new ReserveOutcome(r.isReserved(), List.of());
    }
}
