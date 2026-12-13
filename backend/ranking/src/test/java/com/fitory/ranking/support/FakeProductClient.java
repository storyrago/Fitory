package com.fitory.ranking.support;

import com.fitory.ranking.application.product.ProductCard;
import com.fitory.ranking.application.product.ProductNotFoundException;
import com.fitory.ranking.application.product.ProductStatsRow;
import com.fitory.ranking.application.product.ProductUnavailableException;
import com.fitory.ranking.infra.client.ProductClient;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** product 대신 쓴다. 카드는 숨기지 않은 번호마다 card(번호)를 만든다. */
public class FakeProductClient implements ProductClient {

    private final Set<Long> hidden = ConcurrentHashMap.newKeySet();
    private volatile List<ProductStatsRow> stats = List.of();
    private volatile boolean down;
    private final Map<Long, Long> variantProducts = new ConcurrentHashMap<>();
    private final AtomicInteger variantCalls = new AtomicInteger();

    /** 브랜드{번호}, 상품{번호}, 30000원, 품절 아님. */
    public static ProductCard card(long id) {
        return new ProductCard(id, "브랜드" + id, "상품" + id, "/images/products/" + id + "/main.svg", 30000, 0, 30000,
                false);
    }

    public void stats(ProductStatsRow... rows) {
        this.stats = List.of(rows);
    }

    /** 판매가 멈춘 것처럼 카드에서 뺀다. */
    public void hide(long productId) {
        hidden.add(productId);
    }

    public void down(boolean down) {
        this.down = down;
    }

    public void reset() {
        hidden.clear();
        stats = List.of();
        down = false;
        variantProducts.clear();
        variantCalls.set(0);
    }

    public void variant(long variantId, long productId) {
        variantProducts.put(variantId, productId);
    }

    public int variantCalls() {
        return variantCalls.get();
    }

    @Override
    public List<ProductStatsRow> stats() {
        failIfDown();
        return stats;
    }

    @Override
    public List<ProductCard> cards(Collection<Long> productIds) {
        failIfDown();
        return productIds.stream().distinct().filter(id -> !hidden.contains(id)).map(FakeProductClient::card).toList();
    }

    @Override
    public Map<Long, Long> productIdsOf(Collection<Long> variantIds) {
        variantCalls.incrementAndGet();
        failIfDown();
        Map<Long, Long> found = new HashMap<>();
        for (Long id : variantIds) {
            Long productId = variantProducts.get(id);
            if (productId == null) {
                throw new ProductNotFoundException(id);
            }
            found.put(id, productId);
        }
        return found;
    }

    private void failIfDown() {
        if (down) {
            throw new ProductUnavailableException("product가 응답하지 않습니다(테스트)", null);
        }
    }
}
