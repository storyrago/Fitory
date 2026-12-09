package com.fitory.product.application;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.Fit;
import com.fitory.product.domain.ShoulderType;
import com.fitory.product.domain.Silhouette;
import java.util.List;

/** size가 주문 확정 이벤트를 받아 기준 옷을 저장할 때 쓰는 사이즈 옵션 하나의 정보. */
public record VariantSizeInfo(long productId, long variantId, String brandName, String productName,
                              Category category, String subType, Fit fit, ShoulderType shoulderType,
                              Silhouette silhouette, String sizeLabel, List<SizeMeasurement> measurements) {
}
