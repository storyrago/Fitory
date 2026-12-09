package com.fitory.product.application;

import com.fitory.product.domain.Product;
import com.fitory.product.domain.ProductRepository;
import com.fitory.product.domain.ProductVariant;
import com.fitory.product.domain.ProductVariantRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** size 서비스용 조회. 판매 중지 상품도 돌려준다. 이미 산 옷의 정보는 판매 상태와 상관없이 필요하다. */
@Service
@Transactional(readOnly = true)
public class SizeInfoQueryService {

    private final ProductRepository products;
    private final ProductVariantRepository variants;

    public SizeInfoQueryService(ProductRepository products, ProductVariantRepository variants) {
        this.products = products;
        this.variants = variants;
    }

    public VariantSizeInfo variant(long variantId) {
        ProductVariant v = variants.findWithProductById(variantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        Product p = v.getProduct();
        return new VariantSizeInfo(p.getId(), v.getId(), p.getBrand().getName(), p.getName(),
                p.getCategory(), p.getSubType(), p.getFit(), p.getShoulderType(), p.getSilhouette(),
                v.getSizeLabel(), SizeMeasurement.of(v.getMeasurements()));
    }

    /** 사이즈 옵션은 엔티티의 @OrderBy("sortOrder, id") 순서 그대로다. */
    public ProductSizeInfo product(long productId) {
        Product p = products.findWithBrandById(productId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        List<ProductSizeInfo.Size> sizes = p.getVariants().stream()
                .map(v -> new ProductSizeInfo.Size(v.getId(), v.getSizeLabel(), SizeMeasurement.of(v.getMeasurements())))
                .toList();
        return new ProductSizeInfo(p.getId(), p.getBrand().getName(), p.getName(),
                p.getCategory(), p.getSubType(), p.getFit(), p.getShoulderType(), p.getSilhouette(), sizes);
    }
}
