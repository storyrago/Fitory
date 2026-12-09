package com.fitory.order.application;

import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderCancellation;
import java.util.List;

/** 주문과 그 주문의 취소 건(최신순). 둘 다 품목까지 읽혀 있다. */
public record OrderDetail(Order order, List<OrderCancellation> cancellations) {

    /** 지금 새로 취소를 신청할 수 있는가. 화면의 "취소 신청" 버튼에 쓴다. */
    public boolean cancellable() {
        return order.acceptsCancellation()
                && cancellations.stream().noneMatch(OrderCancellation::isInProgress)
                && order.hasCancellableLine();
    }
}
