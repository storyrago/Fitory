package com.fitory.ranking.application.event;

/** 취소 완료 이벤트의 주문 줄에 구매 기록이 없다. 확정 이벤트가 아직 처리되지 않았을 수 있으므로 다시 한다. */
public class PurchaseNotFoundException extends RuntimeException {

    public PurchaseNotFoundException(long orderLineId) {
        super("주문 줄의 구매 기록이 없습니다: " + orderLineId);
    }
}
