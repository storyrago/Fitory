package com.fitory.order.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** 주문 당시 상품 정보 복사본. */
@Entity
@Table(name = "order_lines")
public class OrderLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    private Long productId;
    private Long variantId;
    private String brandName;
    private String productName;
    private String sizeLabel;
    private String imagePath;
    private int unitPrice;
    private int quantity;

    /** 신청됐거나 처리 중인 취소가 잡아 둔 수량. */
    private int cancelRequestedQuantity;
    private int cancelledQuantity;

    protected OrderLine() {}

    public OrderLine(long productId, long variantId, String brandName, String productName, String sizeLabel,
                     String imagePath, int unitPrice, int quantity) {
        this.productId = productId;
        this.variantId = variantId;
        this.brandName = brandName;
        this.productName = productName;
        this.sizeLabel = sizeLabel;
        this.imagePath = imagePath;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    /** 품목 금액을 계산하는 유일한 곳. 장바구니, 주문서, 주문 기록이 모두 이것을 쓴다. */
    public static int lineAmount(int unitPrice, int quantity) {
        return unitPrice * quantity;
    }

    public int amount() {
        return lineAmount(unitPrice, quantity);
    }

    void attachTo(Order order) {
        this.order = order;
    }

    public int cancellableQuantity() {
        return quantity - cancelledQuantity - cancelRequestedQuantity;
    }

    public int remainingQuantity() {
        return quantity - cancelledQuantity;
    }

    void holdForCancel(int n) {
        if (n < 1 || n > cancellableQuantity()) {
            throw new IllegalArgumentException("취소할 수 없는 수량입니다: 줄 " + id + " 신청 가능 " + cancellableQuantity() + " 요청 " + n);
        }
        cancelRequestedQuantity += n;
    }

    void releaseCancelHold(int n) {
        if (n < 1 || n > cancelRequestedQuantity) {
            throw new IllegalStateException("잡아 둔 수량보다 많이 풀 수 없습니다: 줄 " + id);
        }
        cancelRequestedQuantity -= n;
    }

    void completeCancel(int n) {
        if (n < 1 || n > cancelRequestedQuantity) {
            throw new IllegalStateException("잡아 둔 수량보다 많이 취소할 수 없습니다: 줄 " + id);
        }
        cancelRequestedQuantity -= n;
        cancelledQuantity += n;
    }

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public Long getProductId() { return productId; }
    public Long getVariantId() { return variantId; }
    public String getBrandName() { return brandName; }
    public String getProductName() { return productName; }
    public String getSizeLabel() { return sizeLabel; }
    public String getImagePath() { return imagePath; }
    public int getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public int getCancelRequestedQuantity() { return cancelRequestedQuantity; }
    public int getCancelledQuantity() { return cancelledQuantity; }
}
