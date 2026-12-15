package com.fitory.product.api;

import com.fitory.product.application.ProductDetail;
import com.fitory.product.domain.CodeTable;
import com.fitory.product.domain.MeasurementItem;
import com.fitory.product.domain.StockView;
import com.fitory.product.domain.SubType;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ProductDetailResponse(long id, String name, String description,
                                    String category, String categoryName, String subType, String subTypeName,
                                    String fit, String fitName, String silhouette,
                                    int listPrice, int discountRate, int salePrice,
                                    String status, Brand brand, List<Image> images, SizeChart sizeChart,
                                    List<Stock> stocks,
                                    String thickness, String sheerness, String stretch, Boolean hasLining,
                                    List<Material> materials, List<String> seasons, int wishCount, boolean wished) {

    public record Material(String fiber, int percent) {}

    public record Brand(long id, String name) {}

    public record Image(String type, String path) {}

    public record Item(String code, String name) {}

    public record Size(long variantId, String label, Map<String, BigDecimal> values) {}

    public record SizeChart(List<Item> items, List<Size> sizes) {}

    public record Stock(long variantId, String label, String status, Integer remaining) {}

    static ProductDetailResponse from(ProductDetail d, CodeTable codes) {
        // 사이즈표의 열은 세부 유형의 필수 실측 항목이고 순서도 코드 테이블을 따른다
        List<MeasurementItem> items = codes.requiredItems(d.subType());
        List<Size> sizes = d.variants().stream().map(v -> {
            Map<String, BigDecimal> values = new LinkedHashMap<>();
            for (MeasurementItem item : items) {
                if (v.measurements().containsKey(item)) {
                    values.put(item.name(), v.measurements().get(item));
                }
            }
            return new Size(v.id(), v.label(), values);
        }).toList();
        List<Stock> stocks = d.variants().stream().map(v -> {
            StockView view = StockView.of(v.quantity());
            return new Stock(v.id(), v.label(), view.status().name(), view.remaining());
        }).toList();
        return new ProductDetailResponse(d.id(), d.name(), d.description(),
                d.category().name(), d.category().displayName(),
                d.subType(), codes.subType(d.subType()).map(SubType::name).orElse(d.subType()),
                // 바지는 "세미와이드 · 테이퍼드"처럼 핏과 실루엣을 함께 보여 준다
                d.fit().name(), d.fit().displayName(d.category(), d.silhouette()),
                d.silhouette() == null ? null : d.silhouette().name(),
                d.listPrice(), d.discountRate(), d.salePrice(), d.status().name(),
                new Brand(d.brandId(), d.brandName()),
                d.images().stream().map(i -> new Image(i.type(), i.path())).toList(),
                new SizeChart(items.stream().map(i -> new Item(i.name(), i.displayName())).toList(), sizes),
                stocks,
                nameOrNull(d.thickness()), nameOrNull(d.sheerness()), nameOrNull(d.stretch()), d.hasLining(),
                d.materials().stream().map(m -> new Material(m.fiber().name(), m.percent())).toList(),
                d.seasons().stream().map(Enum::name).toList(), d.wishCount(), d.wished());
    }

    private static String nameOrNull(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
