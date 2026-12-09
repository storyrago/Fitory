package com.fitory.product.application;

import com.fitory.product.domain.ProductSummary;
import java.util.List;

public record ProductListResult(List<ProductSummary> items, long totalCount, int totalPages, int page) {
}
