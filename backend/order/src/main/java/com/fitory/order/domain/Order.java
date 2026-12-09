package com.fitory.order.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private UUID requestId;
    private Long memberId;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    private FailureReason failureReason;

    private int itemsAmount;
    private int shippingFee;
    private int totalAmount;
    private boolean fromCart;
    private boolean workflowStarted;

    private String recipient;
    private String phone;
    private String zipcode;
    private String address1;
    private String address2;

    private Instant createdAt;
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {}

    public static Order place(UUID requestId, long memberId, List<OrderLine> lines, ShippingFeePolicy shipping,
                              ShippingAddress address, boolean fromCart, Instant now) {
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("주문할 품목이 없습니다.");
        }
        OrderAmounts amounts = OrderAmounts.of(lines.stream().map(OrderLine::amount).toList(), shipping);
        Order order = new Order();
        order.requestId = requestId;
        order.memberId = memberId;
        order.status = OrderStatus.PROCESSING;
        order.itemsAmount = amounts.itemsAmount();
        order.shippingFee = amounts.shippingFee();
        order.totalAmount = amounts.totalAmount();
        order.fromCart = fromCart;
        order.workflowStarted = false;
        order.recipient = address.recipient();
        order.phone = address.phone();
        order.zipcode = address.zipcode();
        order.address1 = address.address1();
        order.address2 = address.address2();
        order.createdAt = now;
        order.updatedAt = now;
        for (OrderLine line : lines) {
            line.attachTo(order);
            order.lines.add(line);
        }
        return order;
    }

    /** 처리 중이면 확정한다. 이미 확정이면 아무것도 하지 않는다(액티비티가 다시 실행될 수 있다). */
    public boolean confirm(Instant now) {
        if (status == OrderStatus.CONFIRMED || status == OrderStatus.CANCELLED) {
            return false;
        }
        if (status == OrderStatus.FAILED) {
            throw new IllegalStateException("실패한 주문은 확정할 수 없습니다: " + id);
        }
        status = OrderStatus.CONFIRMED;
        updatedAt = now;
        return true;
    }

    /** 처리 중이면 실패로 바꾼다. 이미 실패면 아무것도 하지 않는다. */
    public boolean fail(FailureReason reason, Instant now) {
        if (status == OrderStatus.FAILED) {
            return false;
        }
        if (status == OrderStatus.CONFIRMED) {
            throw new IllegalStateException("확정된 주문은 실패로 바꿀 수 없습니다: " + id);
        }
        status = OrderStatus.FAILED;
        failureReason = reason;
        updatedAt = now;
        return true;
    }

    public boolean acceptsCancellation() {
        return status == OrderStatus.CONFIRMED;
    }

    public Optional<OrderLine> line(long orderLineId) {
        return lines.stream().filter(l -> Objects.equals(l.getId(), orderLineId)).findFirst();
    }

    public boolean hasCancellableLine() {
        return lines.stream().anyMatch(l -> l.cancellableQuantity() > 0);
    }

    public boolean isPartiallyCancelled() {
        return status == OrderStatus.CONFIRMED && lines.stream().anyMatch(l -> l.getCancelledQuantity() > 0);
    }

    public void holdForCancellation(List<CancellationLine> cancelled) {
        cancelled.forEach(c -> requireLine(c).holdForCancel(c.getQuantity()));
    }

    public void releaseCancellationHold(List<CancellationLine> cancelled) {
        cancelled.forEach(c -> requireLine(c).releaseCancelHold(c.getQuantity()));
    }

    /** 잡아 둔 수량을 취소 완료로 옮긴다. 모든 줄이 전부 취소되면 주문을 CANCELLED로 바꾸고 true. */
    public boolean completeCancellation(List<CancellationLine> cancelled, Instant now) {
        cancelled.forEach(c -> requireLine(c).completeCancel(c.getQuantity()));
        updatedAt = now;
        if (lines.stream().allMatch(l -> l.remainingQuantity() == 0)) {
            status = OrderStatus.CANCELLED;
            return true;
        }
        return false;
    }

    private OrderLine requireLine(CancellationLine c) {
        return line(c.getOrderLineId())
                .orElseThrow(() -> new IllegalArgumentException("주문에 없는 줄입니다: 주문 " + id + " 줄 " + c.getOrderLineId()));
    }

    public Long getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public Long getMemberId() { return memberId; }
    public OrderStatus getStatus() { return status; }
    public FailureReason getFailureReason() { return failureReason; }
    public int getItemsAmount() { return itemsAmount; }
    public int getShippingFee() { return shippingFee; }
    public int getTotalAmount() { return totalAmount; }
    public boolean isFromCart() { return fromCart; }
    public boolean isWorkflowStarted() { return workflowStarted; }
    public String getRecipient() { return recipient; }
    public String getPhone() { return phone; }
    public String getZipcode() { return zipcode; }
    public String getAddress1() { return address1; }
    public String getAddress2() { return address2; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<OrderLine> getLines() { return lines; }
}
