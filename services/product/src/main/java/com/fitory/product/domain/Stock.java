package com.fitory.product.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 사이즈 옵션의 재고. ProductVariant와 연관으로 묶지 않고 번호로만 가리킨다.
 * 실측값과 사이즈 이름은 거의 바뀌지 않고 재고는 1-B부터 주문마다 바뀐다. 재고를 따로 다루기 쉽게 떼어 둔다.
 */
@Entity
@Table(name = "stocks")
public class Stock {

    @Id
    private Long variantId;

    private int quantity;

    protected Stock() {}

    public Long getVariantId() { return variantId; }
    public int getQuantity() { return quantity; }
}
