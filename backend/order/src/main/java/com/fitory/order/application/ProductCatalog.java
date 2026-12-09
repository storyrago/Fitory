package com.fitory.order.application;

import java.util.Collection;
import java.util.Map;

/** product에 사이즈 옵션의 현재 가격과 재고 상태를 묻는 경계. */
public interface ProductCatalog {

    /** 없는 번호는 결과에 없다. product가 응답하지 않으면 DEPENDENCY_UNAVAILABLE. */
    Map<Long, VariantInfo> findVariants(Collection<Long> variantIds);
}
