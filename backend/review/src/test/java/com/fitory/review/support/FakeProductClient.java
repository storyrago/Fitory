package com.fitory.review.support;

import com.fitory.review.application.product.ProductNotFoundException;
import com.fitory.review.application.product.ProductUnavailableException;
import com.fitory.review.application.product.VariantInfo;
import com.fitory.review.infra.client.ProductClient;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** product 대신 넣은 값을 돌려준다. 넣지 않은 variant는 404처럼 ProductNotFoundException. */
public class FakeProductClient implements ProductClient {

    private final Map<Long, VariantInfo> variants = new ConcurrentHashMap<>();
    private final AtomicInteger calls = new AtomicInteger();
    private volatile boolean down;

    /** 상품 5, 브랜드A 반팔티 L. */
    public static VariantInfo tee() {
        return new VariantInfo(5, "브랜드A", "반팔티", "L");
    }

    public void put(long variantId, VariantInfo info) {
        variants.put(variantId, info);
    }

    public void down(boolean down) {
        this.down = down;
    }

    public int variantCalls() {
        return calls.get();
    }

    public void reset() {
        variants.clear();
        calls.set(0);
        down = false;
    }

    @Override
    public VariantInfo variant(long variantId) {
        calls.incrementAndGet();
        if (down) {
            throw new ProductUnavailableException("product가 응답하지 않습니다(테스트)", null);
        }
        VariantInfo info = variants.get(variantId);
        if (info == null) {
            throw new ProductNotFoundException(variantId);
        }
        return info;
    }
}
