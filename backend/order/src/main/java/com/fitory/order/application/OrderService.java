package com.fitory.order.application;

import com.fitory.order.domain.CartItemRepository;
import com.fitory.order.domain.FailureReason;
import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderAmounts;
import com.fitory.order.domain.OrderLine;
import com.fitory.order.domain.OrderRepository;
import com.fitory.order.domain.ShippingAddress;
import com.fitory.order.domain.ShippingFeePolicy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 주문서 계산과 주문 생성.
 * product와 member를 부르는 동안 DB 트랜잭션을 열어 두지 않는다. 저장할 때만 짧은 트랜잭션을 쓴다.
 * 워크플로 시작은 저장이 커밋된 뒤에 한다. 시작에 실패한 주문은 스케줄러가 다시 시작한다(Task 12).
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final int RECOVERY_BATCH = 50;

    private final CartItemRepository cartItems;
    private final OrderRepository orders;
    private final ProductCatalog catalog;
    private final AddressBook addressBook;
    private final OrderWorkflowStarter workflows;
    private final ShippingFeePolicy shipping;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final OrderEventOutbox events;

    public OrderService(CartItemRepository cartItems, OrderRepository orders, ProductCatalog catalog,
                        AddressBook addressBook, OrderWorkflowStarter workflows, ShippingFeePolicy shipping,
                        TransactionTemplate tx, Clock clock, OrderEventOutbox events) {
        this.cartItems = cartItems;
        this.orders = orders;
        this.catalog = catalog;
        this.addressBook = addressBook;
        this.workflows = workflows;
        this.shipping = shipping;
        this.tx = tx;
        this.clock = clock;
        this.events = events;
    }

    /** 현재 판매가로 주문서를 계산한다. 품절은 막지 않는다. 재고 판단은 사가에서 product만 한다. */
    public Quote quote(List<OrderItemInput> items) {
        requireDistinct(items);
        List<Long> ids = items.stream().map(OrderItemInput::variantId).toList();
        Map<Long, VariantInfo> infos = catalog.findVariants(ids);
        List<Long> unavailable = ids.stream()
                .filter(id -> !infos.containsKey(id) || !infos.get(id).onSale())
                .toList();
        if (!unavailable.isEmpty()) {
            throw ApiException.withDetail(ErrorCode.PRODUCT_NOT_AVAILABLE, new UnavailableDetail(unavailable));
        }
        List<QuoteLine> lines = items.stream().map(item -> {
            VariantInfo v = infos.get(item.variantId());
            return new QuoteLine(v.variantId(), v.productId(), v.brandName(), v.productName(), v.sizeLabel(),
                    v.mainImage(), v.salePrice(), item.quantity(),
                    OrderLine.lineAmount(v.salePrice(), item.quantity()), v.stockStatus());
        }).toList();
        OrderAmounts amounts = OrderAmounts.of(lines.stream().map(QuoteLine::lineAmount).toList(), shipping);
        return new Quote(lines, amounts.itemsAmount(), amounts.shippingFee(), amounts.totalAmount());
    }

    public long place(long memberId, PlaceOrderCommand command) {
        Optional<Order> existing = orders.findByRequestId(command.requestId());
        if (existing.isPresent()) {
            return ownedBy(existing.get(), memberId);
        }
        Quote quote = quote(command.items());
        if (quote.totalAmount() != command.expectedTotalAmount()) {
            throw ApiException.withDetail(ErrorCode.PRICE_CHANGED, quote);
        }
        ShippingAddress address = addressBook.find(memberId, command.addressId())
                .orElseThrow(() -> new ApiException(ErrorCode.ADDRESS_NOT_FOUND));
        List<OrderLine> lines = quote.lines().stream()
                .map(l -> new OrderLine(l.productId(), l.variantId(), l.brandName(), l.productName(), l.sizeLabel(),
                        l.mainImage(), l.unitPrice(), l.quantity()))
                .toList();
        Order order;
        try {
            order = tx.execute(status -> orders.save(Order.place(command.requestId(), memberId, lines, shipping,
                    address, command.fromCart(), clock.instant())));
        } catch (DataIntegrityViolationException e) {
            // 같은 요청 번호가 동시에 두 번 들어와 다른 쪽이 먼저 저장했다
            return ownedBy(orders.findByRequestId(command.requestId()).orElseThrow(() -> e), memberId);
        }
        startWorkflow(order);
        return order.getId();
    }

    /** 워크플로를 시작하고 시작했다고 기록한다. 실패하면 false. 주문 생성의 응답은 막지 않는다. */
    public boolean startWorkflow(Order order) {
        try {
            workflows.start(order);
            tx.executeWithoutResult(status -> orders.markWorkflowStarted(order.getId(), clock.instant()));
            return true;
        } catch (RuntimeException e) {
            log.warn("주문 {}의 워크플로를 시작하지 못했습니다. 잠시 후 다시 시도합니다: {}", order.getId(), e.getMessage());
            return false;
        }
    }

    /** 주문 워크플로의 마지막 단계. 장바구니 정리와 확정 이벤트 기록을 같은 트랜잭션에서 한다. */
    @Transactional
    public void markConfirmed(long orderId) {
        Order order = orders.findWithLinesById(orderId).orElseThrow();
        Instant now = clock.instant();
        if (!order.confirm(now)) {
            // 액티비티가 다시 실행됐다. 장바구니도 이벤트도 이미 처리했다
            return;
        }
        if (order.isFromCart()) {
            cartItems.deleteOrdered(order.getMemberId(),
                    order.getLines().stream().map(OrderLine::getVariantId).toList());
        }
        events.orderConfirmed(order, now);
    }

    /** 실패가 정해지는 순간 부른다. 돈과 재고 정리는 워크플로가 뒤에서 계속한다. 장바구니는 그대로 둔다. */
    @Transactional
    public void markFailed(long orderId, FailureReason reason) {
        orders.findById(orderId).orElseThrow().fail(reason, clock.instant());
    }

    /** 저장은 됐는데 워크플로를 시작하지 못한 주문을 다시 시작한다. */
    public int retryWorkflowStarts(Duration olderThan) {
        List<Long> ids = orders.findWorkflowNotStarted(clock.instant().minus(olderThan), Limit.of(RECOVERY_BATCH));
        int started = 0;
        for (long id : ids) {
            if (startWorkflow(orders.findWithLinesById(id).orElseThrow())) {
                started++;
            }
        }
        return started;
    }

    private static long ownedBy(Order order, long memberId) {
        if (order.getMemberId() != memberId) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "requestId", "주문 요청 번호가 올바르지 않습니다.");
        }
        return order.getId();
    }

    private static void requireDistinct(List<OrderItemInput> items) {
        Set<Long> seen = new HashSet<>();
        for (OrderItemInput item : items) {
            if (!seen.add(item.variantId())) {
                throw ApiException.field(ErrorCode.INVALID_INPUT, "items", "같은 사이즈 옵션이 두 번 들어 있습니다.");
            }
        }
    }
}
