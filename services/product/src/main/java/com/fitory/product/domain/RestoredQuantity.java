package com.fitory.product.domain;

/** 한 주문에서 옵션별로 지금까지 되돌린 수량. */
public interface RestoredQuantity {

    Long getVariantId();

    Long getQuantity();
}
