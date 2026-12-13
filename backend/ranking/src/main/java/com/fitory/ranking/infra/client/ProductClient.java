package com.fitory.ranking.infra.client;

import com.fitory.ranking.application.product.ProductCard;
import com.fitory.ranking.application.product.ProductStatsRow;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** product의 내부 API. 받지 못하면 ProductUnavailableException. */
public interface ProductClient {

    /** 판매 중인 상품 전체의 통계. */
    List<ProductStatsRow> stats();

    /** 판매 중인 상품의 카드. 없거나 판매 중이 아닌 번호는 빠지고, 순서는 보장하지 않는다. 번호가 없으면 부르지 않는다. */
    List<ProductCard> cards(Collection<Long> productIds);

    /** variant 번호 → 상품 번호. product가 모르는 variant가 하나라도 있으면 ProductNotFoundException. */
    Map<Long, Long> productIdsOf(Collection<Long> variantIds);
}
