package com.fitory.order.application;

import java.util.List;

public record AdminCancellationPage(List<AdminCancellationItem> items, long totalCount, int totalPages, int page) {
}
