package com.fitory.size.application.product;

import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.MeasurementItem;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.math.BigDecimal;
import java.util.Map;

/** product의 사이즈 옵션 하나와 그 상품 정보. 주문 확정 때 기준 옷으로 복사한다. */
public record VariantSizeInfo(long productId, long variantId, String brandName, String productName,
                              Category category, SubType subType, Fit fit, ShoulderType shoulderType,
                              Silhouette silhouette, String sizeLabel, Map<MeasurementItem, BigDecimal> measurements) {

    public VariantSizeInfo {
        measurements = Map.copyOf(measurements);
    }
}
