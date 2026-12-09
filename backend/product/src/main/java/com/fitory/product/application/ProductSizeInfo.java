package com.fitory.product.application;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.Fit;
import com.fitory.product.domain.ShoulderType;
import com.fitory.product.domain.Silhouette;
import java.util.List;

/** size가 추천을 계산할 때 쓰는 상품 정보와 모든 사이즈의 실측. sizes는 상품의 사이즈 순서(작은 것부터)다. */
public record ProductSizeInfo(long productId, String brandName, String productName,
                              Category category, String subType, Fit fit, ShoulderType shoulderType,
                              Silhouette silhouette, List<Size> sizes) {

    public record Size(long variantId, String sizeLabel, List<SizeMeasurement> measurements) {}
}
