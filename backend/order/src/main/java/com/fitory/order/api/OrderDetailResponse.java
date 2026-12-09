package com.fitory.order.api;

import com.fitory.order.application.OrderDetail;
import com.fitory.order.domain.FailureReason;
import com.fitory.order.domain.Order;
import com.fitory.order.domain.OrderStatus;
import java.time.Instant;
import java.util.List;

public record OrderDetailResponse(long id, OrderStatus status, FailureReason failureReason, int itemsAmount,
                                  int shippingFee, int totalAmount, String recipient, String phone, String zipcode,
                                  String address1, String address2, Instant createdAt,
                                  List<OrderLineResponse> lines, boolean cancellable,
                                  List<CancellationResponse> cancellations) {

    static OrderDetailResponse from(OrderDetail d) {
        Order o = d.order();
        return new OrderDetailResponse(o.getId(), o.getStatus(), o.getFailureReason(), o.getItemsAmount(),
                o.getShippingFee(), o.getTotalAmount(), o.getRecipient(), o.getPhone(), o.getZipcode(),
                o.getAddress1(), o.getAddress2(), o.getCreatedAt(),
                o.getLines().stream().map(OrderLineResponse::from).toList(), d.cancellable(),
                d.cancellations().stream().map(CancellationResponse::from).toList());
    }
}
