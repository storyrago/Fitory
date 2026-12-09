package com.fitory.product.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** 등록하려는 상품. 저장하기 전에 violations로 규칙을 검사한다. DB 제약이 같은 규칙을 한 번 더 막는다. */
public record ProductDraft(long brandId, Category category, String subType, Fit fit, ShoulderType shoulderType,
                           Silhouette silhouette, String name, String description,
                           int listPrice, int discountRate, ProductStatus status, Instant createdAt,
                           List<ImageDraft> images, List<VariantDraft> variants) {

    public List<String> violations(CodeTable codes) {
        List<String> violations = new ArrayList<>();
        if (!codes.isPair(subType, category)) {
            violations.add("카테고리와 세부 유형의 짝이 맞지 않습니다: " + category + ", " + subType);
        }
        boolean bottom = category == Category.BOTTOM;
        if ((shoulderType != null) == bottom) {
            violations.add("상의와 아우터는 어깨 구조가 있어야 하고 바지는 없어야 합니다: " + category + ", " + shoulderType);
        }
        if ((silhouette != null) != bottom) {
            violations.add("바지는 실루엣이 있어야 하고 상의와 아우터는 없어야 합니다: " + category + ", " + silhouette);
        }
        if (listPrice <= 0) {
            violations.add("정가는 0보다 커야 합니다");
        }
        if (discountRate < 0 || discountRate > 99) {
            violations.add("할인율은 0 이상 99 이하여야 합니다");
        }
        if (variants.isEmpty()) {
            violations.add("사이즈 옵션이 하나 이상 있어야 합니다");
        }
        List<MeasurementItem> required = codes.requiredItems(subType);
        for (VariantDraft variant : variants) {
            if (variant.quantity() < 0) {
                violations.add(variant.sizeLabel() + " 사이즈의 재고는 0 이상이어야 합니다");
            }
            for (MeasurementItem item : required) {
                if (!variant.measurements().containsKey(item)) {
                    violations.add(variant.sizeLabel() + " 사이즈에 " + item.displayName() + " 실측값이 없습니다");
                }
            }
            variant.measurements().forEach((item, value) -> {
                if (value.signum() <= 0) {
                    violations.add(variant.sizeLabel() + " 사이즈의 " + item.displayName() + " 실측값은 0보다 커야 합니다");
                }
            });
        }
        return violations;
    }
}
