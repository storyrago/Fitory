package com.fitory.size.domain.recommend;

import com.fitory.size.application.product.SizeOption;
import com.fitory.size.domain.Category;
import com.fitory.size.domain.Fit;
import com.fitory.size.domain.ShoulderType;
import com.fitory.size.domain.Silhouette;
import com.fitory.size.domain.SubType;
import java.util.List;

/** 사용자가 보고 있는 상품. sizes는 작은 사이즈부터. 하나뿐이면 FREE다. */
public record TargetProduct(Category category, SubType subType, Fit fit, ShoulderType shoulderType,
                            Silhouette silhouette, List<SizeOption> sizes) {

    public TargetProduct {
        sizes = List.copyOf(sizes);
    }
}
