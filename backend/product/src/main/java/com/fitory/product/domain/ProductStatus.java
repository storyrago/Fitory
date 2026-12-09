package com.fitory.product.domain;

/** 판매자가 이 상품을 팔기로 했는가. 품절은 여기에 없고 재고에서 계산한다. */
public enum ProductStatus {
    ON_SALE, STOPPED
}
