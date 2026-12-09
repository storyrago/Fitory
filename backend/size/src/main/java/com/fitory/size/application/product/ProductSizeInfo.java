package com.fitory.size.application.product;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.util.List;

/** 상품 하나와 모든 사이즈 옵션. sizes는 작은 사이즈부터(product가 준 순서). 사이즈가 하나면 FREE. */
public record ProductSizeInfo(long productId, String brandName, String productName, Category category,
                              SubType subType, Fit fit, ShoulderType shoulderType, Silhouette silhouette,
                              List<SizeOption> sizes) {

    public ProductSizeInfo {
        sizes = List.copyOf(sizes);
    }
}
