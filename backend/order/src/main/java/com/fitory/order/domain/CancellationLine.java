package com.fitory.order.domain;

import jakarta.persistence.Embeddable;

/** 취소 건의 줄별 수량. 재고 복구에 쓰도록 옵션 번호를 함께 둔다. */
@Embeddable
public class CancellationLine {

    private Long orderLineId;
    private Long variantId;
    private int quantity;

    protected CancellationLine() {}

    public CancellationLine(long orderLineId, long variantId, int quantity) {
        this.orderLineId = orderLineId;
        this.variantId = variantId;
        this.quantity = quantity;
    }

    public Long getOrderLineId() { return orderLineId; }
    public Long getVariantId() { return variantId; }
    public int getQuantity() { return quantity; }
}
