package com.fitory.product.domain;

/**
 * 주문별 재고 차감 기록의 상태.
 * CANCELLED_BEFORE_DEDUCT는 차감보다 복구가 먼저 처리된 경우다. 뒤늦게 온 차감은 이 기록을 보고 차감하지 않는다.
 */
public enum ReservationStatus {
    DEDUCTED, OUT_OF_STOCK, RESTORED, CANCELLED_BEFORE_DEDUCT
}
