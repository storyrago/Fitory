package com.fitory.size.support;

import com.fitory.size.application.product.ProductNotFoundException;
import com.fitory.size.application.product.ProductSizeInfo;
import com.fitory.size.application.product.ProductUnavailableException;
import com.fitory.size.application.product.VariantSizeInfo;
import com.fitory.size.infra.client.ProductSizeClient;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/** product 대신 테스트가 넣은 사이즈 정보를 돌려준다. down이면 product가 응답하지 않는 것처럼 실패한다. */
public class FakeProductSizeClient implements ProductSizeClient {

    private final Map<Long, VariantSizeInfo> variants = new ConcurrentHashMap<>();
    private final Map<Long, ProductSizeInfo> products = new ConcurrentHashMap<>();
    private final AtomicInteger variantCalls = new AtomicInteger();
    private final List<Long> requestedProductIds = new CopyOnWriteArrayList<>();
    private volatile boolean down;

    public void put(VariantSizeInfo info) {
        variants.put(info.variantId(), info);
    }

    public void put(ProductSizeInfo info) {
        products.put(info.productId(), info);
    }

    public void down(boolean down) {
        this.down = down;
    }

    /** variant()가 불린 횟수. 실패한 호출도 센다. */
    public int variantCalls() {
        return variantCalls.get();
    }

    /** product(...)가 불린 상품 번호. 부른 순서대로. */
    public List<Long> requestedProductIds() {
        return requestedProductIds;
    }

    public void reset() {
        requestedProductIds.clear();
        variants.clear();
        products.clear();
        variantCalls.set(0);
        down = false;
    }

    @Override
    public VariantSizeInfo variant(long variantId) {
        variantCalls.incrementAndGet();
        if (down) {
            throw new ProductUnavailableException("product가 응답하지 않습니다(테스트)");
        }
        VariantSizeInfo info = variants.get(variantId);
        if (info == null) {
            throw new ProductNotFoundException(variantId);
        }
        return info;
    }

    @Override
    public ProductSizeInfo product(long productId) {
        requestedProductIds.add(productId);
        if (down) {
            throw new ProductUnavailableException("product가 응답하지 않습니다(테스트)");
        }
        ProductSizeInfo info = products.get(productId);
        if (info == null) {
            throw new ProductNotFoundException(productId);
        }
        return info;
    }
}
