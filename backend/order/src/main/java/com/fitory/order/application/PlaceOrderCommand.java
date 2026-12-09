package com.fitory.order.application;

import java.util.List;
import java.util.UUID;

public record PlaceOrderCommand(UUID requestId, List<OrderItemInput> items, long addressId,
                                int expectedTotalAmount, boolean fromCart) {
}
