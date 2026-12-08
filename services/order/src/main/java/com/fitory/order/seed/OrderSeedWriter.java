package com.fitory.order.seed;

import com.fitory.order.application.OrderEventOutbox;
import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderRepository;
import com.fitory.order.domain.ShippingAddress;
import com.fitory.order.domain.ShippingFeePolicy;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 시드 주문을 확정 상태로 저장하고 확정 이벤트를 아웃박스에 쓴다. 사가를 거치지 않으므로 재고 차감과 결제 기록은 없다.
 * 그래서 시드 주문은 취소하지 않는다. 취소를 승인하면 payment의 환불이 결제를 찾지 못한다.
 */
@Component
public class OrderSeedWriter {

    private static final ShippingAddress DEMO_ADDRESS =
            new ShippingAddress("여러벌회원", "01020260003", "04524", "서울시 중구 세종대로 110", "101호");

    private final OrderRepository orders;
    private final OrderEventOutbox events;
    private final ShippingFeePolicy shipping;

    public OrderSeedWriter(OrderRepository orders, OrderEventOutbox events, ShippingFeePolicy shipping) {
        this.orders = orders;
        this.events = events;
        this.shipping = shipping;
    }

    public boolean exists(UUID requestId) {
        return orders.findByRequestId(requestId).isPresent();
    }

    /** 모두 넣거나 하나도 넣지 않는다. */
    @Transactional
    public void write(long memberId, List<SeedOrder> seedOrders) {
        for (SeedOrder seed : seedOrders) {
            Order order = Order.place(seed.requestId(), memberId, seed.lines(), shipping, DEMO_ADDRESS, false,
                    seed.placedAt());
            order.confirm(seed.confirmedAt());
            // 줄 번호가 이벤트에 들어가므로 먼저 저장해 번호를 받는다
            orders.saveAndFlush(order);
            // 워크플로 재시작 스케줄러가 건드리지 않게 시작한 것으로 표시한다. 상태가 이미 CONFIRMED라 대상도 아니다
            orders.markWorkflowStarted(order.getId(), seed.confirmedAt());
            events.orderConfirmed(order, seed.confirmedAt());
        }
    }
}
