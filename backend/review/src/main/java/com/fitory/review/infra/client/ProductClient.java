package com.fitory.review.infra.client;

import com.fitory.review.application.product.VariantInfo;

/** product의 내부 API. 404면 ProductNotFoundException, 그 밖의 실패는 ProductUnavailableException. */
public interface ProductClient {

    VariantInfo variant(long variantId);
}
