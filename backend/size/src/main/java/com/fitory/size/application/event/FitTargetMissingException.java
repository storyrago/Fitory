package com.fitory.size.application.event;

/**
 * 후기 핏 이벤트가 가리키는 기준 옷이 아직 없다. 주문 확정 이벤트보다 먼저 온 경우라 잠시 뒤 다시 한다.
 * 정해진 횟수 뒤에도 없으면 DLT로 간다(size.events.fit-target-retry).
 */
public class FitTargetMissingException extends RuntimeException {

    public FitTargetMissingException(long orderLineId) {
        super("후기 핏을 표시할 기준 옷이 아직 없습니다. 주문 줄 " + orderLineId);
    }
}
