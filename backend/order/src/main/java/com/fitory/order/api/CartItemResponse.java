package com.fitory.order.api;

import com.fitory.order.domain.CartItem;

public record CartItemResponse(long id, long variantId, int quantity) {

    static CartItemResponse from(CartItem item) {
        return new CartItemResponse(item.getId(), item.getVariantId(), item.getQuantity());
    }
}
