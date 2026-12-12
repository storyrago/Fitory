package com.fitory.review.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** 후기 작성 자격. 주문 확정 이벤트로 만들고 취소 완료 이벤트로 남은 수량을 줄인다. */
@Entity
@Table(name = "review_eligibilities")
public class ReviewEligibility {

    @Id
    private Long orderLineId;

    private Long memberId;
    private Long orderId;
    private Long productId;
    private Long variantId;
    private String brandName;
    private String productName;
    private String sizeLabel;
    private int quantity;
    private int cancelledQuantity;
    private Instant confirmedAt;

    protected ReviewEligibility() {}

    public ReviewEligibility(long orderLineId, long memberId, long orderId, long productId, long variantId,
                             String brandName, String productName, String sizeLabel, int quantity,
                             Instant confirmedAt) {
        this.orderLineId = orderLineId;
        this.memberId = memberId;
        this.orderId = orderId;
        this.productId = productId;
        this.variantId = variantId;
        this.brandName = brandName;
        this.productName = productName;
        this.sizeLabel = sizeLabel;
        this.quantity = quantity;
        this.confirmedAt = confirmedAt;
    }

    public int remainingQuantity() {
        return quantity - cancelledQuantity;
    }

    /** 이번에 취소된 수량을 더한다(누적이 아니다). 주문 수량을 넘으면 주문 수량에서 멈춘다. */
    public void cancel(int cancelled) {
        if (cancelled <= 0) {
            throw new IllegalArgumentException("취소 수량은 0보다 커야 합니다: " + cancelled);
        }
        cancelledQuantity = Math.min(quantity, cancelledQuantity + cancelled);
    }

    public ReviewLineStatus status(boolean hasReview) {
        if (remainingQuantity() == 0) {
            return ReviewLineStatus.CANCELLED;
        }
        return hasReview ? ReviewLineStatus.WRITTEN : ReviewLineStatus.WRITABLE;
    }

    public Long getOrderLineId() { return orderLineId; }
    public Long getMemberId() { return memberId; }
    public Long getOrderId() { return orderId; }
    public Long getProductId() { return productId; }
    public Long getVariantId() { return variantId; }
    public String getBrandName() { return brandName; }
    public String getProductName() { return productName; }
    public String getSizeLabel() { return sizeLabel; }
    public int getQuantity() { return quantity; }
    public int getCancelledQuantity() { return cancelledQuantity; }
    public Instant getConfirmedAt() { return confirmedAt; }
}
