package com.fitory.order.api;

import com.fitory.order.domain.OrderLine;

public record OrderLineResponse(long variantId, long productId, String brandName, String productName,
                                String sizeLabel, String imagePath, int unitPrice, int quantity, int lineAmount,
                                long orderLineId, int cancelledQuantity, int cancelRequestedQuantity,
                                int cancellableQuantity) {

    static OrderLineResponse from(OrderLine l) {
        return new OrderLineResponse(l.getVariantId(), l.getProductId(), l.getBrandName(), l.getProductName(),
                l.getSizeLabel(), l.getImagePath(), l.getUnitPrice(), l.getQuantity(), l.amount(),
                l.getId(), l.getCancelledQuantity(), l.getCancelRequestedQuantity(), l.cancellableQuantity());
    }
}
