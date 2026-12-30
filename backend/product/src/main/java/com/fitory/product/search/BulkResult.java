package com.fitory.product.search;

import java.util.Map;

/** @param rejected OpenSearch가 받지 않은 문서. 상품 번호 → 이유 */
public record BulkResult(Map<Long, String> rejected) {
}
