package com.fitory.order.application;

public record QuoteLine(long variantId, long productId, String brandName, String productName, String sizeLabel,
                        String mainImage, int unitPrice, int quantity, int lineAmount, String stockStatus) {
}
