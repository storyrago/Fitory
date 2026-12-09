package com.fitory.order.application;

import com.fitory.order.domain.CartItem;
import com.fitory.order.domain.OrderLine;

/** 장바구니 한 줄과 그 옵션의 현재 정보. product가 그 옵션을 모르면 info가 null이다(판매 종료). */
public record CartLine(CartItem item, VariantInfo info) {

    public boolean available() {
        return info != null && info.onSale() && !info.soldOut();
    }

    public Integer lineAmount() {
        return info == null ? null : OrderLine.lineAmount(info.salePrice(), item.getQuantity());
    }
}
