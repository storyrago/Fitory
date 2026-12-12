package com.fitory.product.domain;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** 혼용률 한 줄(섬유와 비율). */
@Embeddable
public class ProductMaterial {

    @Enumerated(EnumType.STRING)
    private Fiber fiber;

    private int percent;

    protected ProductMaterial() {}

    public ProductMaterial(Fiber fiber, int percent) {
        this.fiber = fiber;
        this.percent = percent;
    }

    public Fiber getFiber() { return fiber; }
    public int getPercent() { return percent; }
}
