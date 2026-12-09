package com.fitory.product.application;

import com.fitory.product.domain.Product;
import com.fitory.product.domain.ProductImage;
import com.fitory.product.domain.ProductVariant;
import com.fitory.product.domain.ProductVariantRepository;
import com.fitory.product.domain.Stock;
import com.fitory.product.domain.StockRepository;
import com.fitory.product.domain.StockView;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VariantQueryService {

    public static final int MAX_IDS = 50;

    private final ProductVariantRepository variants;
    private final StockRepository stocks;

    public VariantQueryService(ProductVariantRepository variants, StockRepository stocks) {
        this.variants = variants;
        this.stocks = stocks;
    }

    /** 없는 번호는 빼고, 요청한 순서대로 돌려준다. */
    public List<VariantInfo> find(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > MAX_IDS || ids.contains(null)) {
            throw ApiException.field(ErrorCode.INVALID_INPUT, "ids", "사이즈 옵션 번호를 1개 이상 50개 이하로 보내 주세요.");
        }
        Map<Long, ProductVariant> found = variants.findWithProductByIdIn(ids).stream()
                .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
        Map<Long, Integer> quantities = stocks.findAllById(found.keySet()).stream()
                .collect(Collectors.toMap(Stock::getVariantId, Stock::getQuantity));
        return ids.stream().distinct()
                .map(found::get)
                .filter(Objects::nonNull)
                .map(v -> toInfo(v, quantities.getOrDefault(v.getId(), 0)))
                .toList();
    }

    private static VariantInfo toInfo(ProductVariant v, int quantity) {
        Product p = v.getProduct();
        String mainImage = p.getImages().stream()
                .filter(i -> "MAIN".equals(i.getType()))
                .map(ProductImage::getPath)
                .findFirst()
                .orElse(null);
        StockView stock = StockView.of(quantity);
        return new VariantInfo(v.getId(), p.getId(), p.getBrand().getName(), p.getName(), v.getSizeLabel(),
                mainImage, p.getSalePrice(), p.getStatus(), stock.status(), stock.remaining());
    }
}
