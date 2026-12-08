package com.fitory.size.application.event;

/** 취소 완료 이벤트의 주문 줄에 해당하는 기준 옷이 없다. 확정 이벤트가 아직 처리되지 않았을 수 있으므로 재시도한다. */
public class GarmentNotFoundException extends RuntimeException {

    public GarmentNotFoundException(long orderLineId) {
        super("주문 줄의 기준 옷이 없습니다: " + orderLineId);
    }
}
