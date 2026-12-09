package com.fitory.size.infra.client;

import com.fitory.size.application.product.ProductSizeInfo;
import com.fitory.size.application.product.VariantSizeInfo;

/**
 * product의 사이즈용 내부 API. 404면 ProductNotFoundException, 그 밖의 실패는 ProductUnavailableException.
 */
public interface ProductSizeClient {

    VariantSizeInfo variant(long variantId);

    ProductSizeInfo product(long productId);
}
