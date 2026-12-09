package com.fitory.order.api;

import com.fitory.order.application.CartLine;
import com.fitory.order.application.VariantInfo;

/** product가 그 옵션을 모르면(판매 종료) 상품 필드는 null이다. */
public record CartLineResponse(long id, long variantId, int quantity, Long productId, String brandName,
                               String productName, String sizeLabel, String mainImage, Integer salePrice,
                               Integer lineAmount, String stockStatus, Integer remaining, boolean available) {

    static CartLineResponse from(CartLine line) {
        VariantInfo info = line.info();
        return new CartLineResponse(line.item().getId(), line.item().getVariantId(), line.item().getQuantity(),
                info == null ? null : info.productId(),
                info == null ? null : info.brandName(),
                info == null ? null : info.productName(),
                info == null ? null : info.sizeLabel(),
                info == null ? null : info.mainImage(),
                info == null ? null : info.salePrice(),
                line.lineAmount(),
                info == null ? null : info.stockStatus(),
                info == null ? null : info.remaining(),
                line.available());
    }
}
