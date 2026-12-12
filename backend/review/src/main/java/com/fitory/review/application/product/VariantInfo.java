package com.fitory.review.application.product;

/** 후기 자격에 복사해 두는 상품 정보. product의 /internal/variants/{id}/size-info에서 받는다. */
public record VariantInfo(long productId, String brandName, String productName, String sizeLabel) {
}
