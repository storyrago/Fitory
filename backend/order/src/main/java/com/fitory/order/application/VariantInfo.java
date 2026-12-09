package com.fitory.order.application;

/** product의 /internal/variants 응답 한 줄. 필드 이름이 product와의 약속이다. */
public record VariantInfo(long variantId, long productId, String brandName, String productName, String sizeLabel,
                          String mainImage, int salePrice, String productStatus, String stockStatus,
                          Integer remaining) {

    public boolean onSale() {
        return "ON_SALE".equals(productStatus);
    }

    public boolean soldOut() {
        return "SOLD_OUT".equals(stockStatus);
    }
}
