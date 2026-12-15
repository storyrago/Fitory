package com.fitory.product.application;

import com.fitory.product.domain.ProductListItem;
import java.util.List;

public record ProductListResult(List<ProductListItem> items, long totalCount, int totalPages, int page) {
}
