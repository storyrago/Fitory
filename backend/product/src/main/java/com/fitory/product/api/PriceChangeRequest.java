package com.fitory.product.api;

/** 값 검사는 서비스가 한다. 빠진 값도 같은 오류 형식으로 안내하려고 Integer로 받는다. */
public record PriceChangeRequest(Integer listPrice, Integer discountRate) {
}
