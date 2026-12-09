package com.fitory.order.support;

import com.fitory.order.application.ApiException;
import com.fitory.order.application.ErrorCode;
import com.fitory.order.application.ProductCatalog;
import com.fitory.order.application.VariantInfo;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** product 대신 테스트가 넣은 사이즈 옵션을 돌려준다. down이면 product가 응답하지 않는 것처럼 실패한다. */
public class FakeProductCatalog implements ProductCatalog {

    private final Map<Long, VariantInfo> variants = new ConcurrentHashMap<>();
    private volatile boolean down;

    public void put(VariantInfo info) {
        variants.put(info.variantId(), info);
    }

    public void remove(long variantId) {
        variants.remove(variantId);
    }

    public void down(boolean down) {
        this.down = down;
    }

    public void reset() {
        variants.clear();
        down = false;
    }

    @Override
    public Map<Long, VariantInfo> findVariants(Collection<Long> variantIds) {
        if (variantIds.isEmpty()) {
            return Map.of();
        }
        if (down) {
            throw new ApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
        }
        Map<Long, VariantInfo> found = new HashMap<>();
        for (Long id : variantIds) {
            VariantInfo info = variants.get(id);
            if (info != null) {
                found.put(id, info);
            }
        }
        return found;
    }
}
