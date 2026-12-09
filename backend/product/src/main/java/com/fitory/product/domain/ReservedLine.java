package com.fitory.product.domain;

import jakarta.persistence.Embeddable;

@Embeddable
public class ReservedLine {

    private Long variantId;
    private int quantity;

    protected ReservedLine() {}

    public ReservedLine(long variantId, int quantity) {
        this.variantId = variantId;
        this.quantity = quantity;
    }

    public Long getVariantId() { return variantId; }
    public int getQuantity() { return quantity; }
}
