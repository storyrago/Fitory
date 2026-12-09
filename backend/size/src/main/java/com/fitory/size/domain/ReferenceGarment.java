package com.fitory.size.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 기준 옷. 주문 확정 이벤트를 받은 시점의 상품 정보 복사본이다. 주문 줄 하나에 하나.
 * 추천 계산에는 isUsable()인 것만 쓴다.
 */
@Entity
@Table(name = "reference_garments")
public class ReferenceGarment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;
    private Long orderId;
    private Long orderLineId;
    private Long productId;
    private Long variantId;
    private String brandName;
    private String productName;
    private String sizeLabel;

    @Enumerated(EnumType.STRING)
    private Category category;

    @Enumerated(EnumType.STRING)
    private SubType subType;

    @Enumerated(EnumType.STRING)
    private Fit fit;

    @Enumerated(EnumType.STRING)
    private ShoulderType shoulderType;

    @Enumerated(EnumType.STRING)
    private Silhouette silhouette;

    private int quantity;
    private int cancelledQuantity;
    private boolean included;
    private Instant purchasedAt;

    @Enumerated(EnumType.STRING)
    private FitFeedback fitFeedback;

    private Instant fitFeedbackAt;

    @ElementCollection
    @CollectionTable(name = "reference_garment_measurements", joinColumns = @JoinColumn(name = "garment_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "item")
    @Column(name = "value_cm")
    private Map<MeasurementItem, BigDecimal> measurements = new HashMap<>();

    protected ReferenceGarment() {}

    public ReferenceGarment(long memberId, long orderId, long orderLineId, long productId, long variantId,
                            String brandName, String productName, String sizeLabel, Category category,
                            SubType subType, Fit fit, ShoulderType shoulderType, Silhouette silhouette,
                            int quantity, Instant purchasedAt, Map<MeasurementItem, BigDecimal> measurements) {
        if (quantity < 1) {
            throw new IllegalArgumentException("주문 수량은 1 이상이어야 합니다: " + quantity);
        }
        this.memberId = memberId;
        this.orderId = orderId;
        this.orderLineId = orderLineId;
        this.productId = productId;
        this.variantId = variantId;
        this.brandName = brandName;
        this.productName = productName;
        this.sizeLabel = sizeLabel;
        this.category = category;
        this.subType = subType;
        this.fit = fit;
        this.shoulderType = shoulderType;
        this.silhouette = silhouette;
        this.quantity = quantity;
        this.cancelledQuantity = 0;
        this.included = true;
        this.purchasedAt = purchasedAt;
        this.measurements.putAll(measurements);
    }

    public int remainingQuantity() {
        return quantity - cancelledQuantity;
    }

    /** 추천 계산에 쓰는가: 사용자가 빼지 않았고 취소되지 않은 수량이 남아 있다. */
    public boolean isUsable() {
        return included && remainingQuantity() > 0;
    }

    public void setIncluded(boolean included) {
        this.included = included;
    }

    /** 취소 완료 이벤트의 수량만큼 줄인다. 남은 수량은 0 아래로 내려가지 않는다. */
    public void cancel(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("취소 수량은 1 이상이어야 합니다: " + quantity);
        }
        this.cancelledQuantity = Math.min(this.quantity, this.cancelledQuantity + quantity);
    }

    /** 핏 표시를 붙이거나(feedback) 지운다(null). 지우면 시각도 비운다. */
    public void markFitFeedback(FitFeedback feedback, Instant at) {
        this.fitFeedback = feedback;
        this.fitFeedbackAt = feedback == null ? null : at;
    }

    public Long getId() { return id; }
    public Long getMemberId() { return memberId; }
    public Long getOrderId() { return orderId; }
    public Long getOrderLineId() { return orderLineId; }
    public Long getProductId() { return productId; }
    public Long getVariantId() { return variantId; }
    public String getBrandName() { return brandName; }
    public String getProductName() { return productName; }
    public String getSizeLabel() { return sizeLabel; }
    public Category getCategory() { return category; }
    public SubType getSubType() { return subType; }
    public Fit getFit() { return fit; }
    public ShoulderType getShoulderType() { return shoulderType; }
    public Silhouette getSilhouette() { return silhouette; }
    public int getQuantity() { return quantity; }
    public int getCancelledQuantity() { return cancelledQuantity; }
    public boolean isIncluded() { return included; }
    public Instant getPurchasedAt() { return purchasedAt; }
    public FitFeedback getFitFeedback() { return fitFeedback; }
    public Instant getFitFeedbackAt() { return fitFeedbackAt; }

    /** 바꿀 수 없는 Map. 트랜잭션 안에서 읽는다(지연 로딩). */
    public Map<MeasurementItem, BigDecimal> getMeasurements() {
        return Collections.unmodifiableMap(measurements);
    }
}
