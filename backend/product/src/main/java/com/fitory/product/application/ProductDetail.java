package com.fitory.product.application;

import com.fitory.product.domain.Category;
import com.fitory.product.domain.Fiber;
import com.fitory.product.domain.Fit;
import com.fitory.product.domain.MeasurementItem;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.Season;
import com.fitory.product.domain.Sheerness;
import com.fitory.product.domain.Silhouette;
import com.fitory.product.domain.Stretch;
import com.fitory.product.domain.Thickness;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 상세 화면에 필요한 값을 엔티티에서 옮겨 담은 것. 트랜잭션 밖에서도 안전하게 읽을 수 있다. 어깨 구조는 화면에 보이지 않아 싣지 않는다. */
public record ProductDetail(long id, String name, String description, Category category, String subType, Fit fit,
                            Silhouette silhouette, int listPrice, int discountRate, int salePrice, ProductStatus status,
                            long brandId, String brandName, List<Image> images, List<Variant> variants,
                            Thickness thickness, Sheerness sheerness, Stretch stretch, Boolean hasLining,
                            List<Material> materials, List<Season> seasons, int wishCount, boolean wished) {

    public record Image(String type, String path) {}

    public record Variant(long id, String label, int quantity, Map<MeasurementItem, BigDecimal> measurements) {}

    public record Material(Fiber fiber, int percent) {}
}
