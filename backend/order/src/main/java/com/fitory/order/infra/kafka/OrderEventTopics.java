package com.fitory.order.infra.kafka;

/** 주문 이벤트 토픽. 이름과 파티션 수는 받는 쪽(size)과의 약속이다. */
public final class OrderEventTopics {

    public static final String ORDER_EVENTS = "order-events";
    /** 받는 쪽이 끝내 처리하지 못한 이벤트를 넣는 곳. 사람이 보고 판단한다. */
    public static final String ORDER_EVENTS_DLT = "order-events.DLT";
    /** 키가 주문 번호라 같은 주문의 이벤트는 한 파티션에 순서대로 들어간다. */
    public static final int PARTITIONS = 3;

    private OrderEventTopics() {}
}
