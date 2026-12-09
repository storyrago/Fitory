package com.fitory.order.application;

import java.util.List;

public record OrderPage(List<OrderSummary> items, long totalCount, int totalPages, int page) {
}
