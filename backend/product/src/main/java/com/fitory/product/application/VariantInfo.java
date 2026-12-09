package com.fitory.product.application;

import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.StockStatus;

/** order가 장바구니와 주문 금액 계산에 쓰는 사이즈 옵션 정보. */
public record VariantInfo(long variantId, long productId, String brandName, String productName, String sizeLabel,
                          String mainImage, int salePrice, ProductStatus productStatus,
                          StockStatus stockStatus, Integer remaining) {
}
