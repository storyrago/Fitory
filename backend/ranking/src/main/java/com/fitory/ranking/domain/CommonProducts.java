package com.fitory.ranking.domain;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 많이 팔려 남과 겹치기 쉬운 상품(설계서 5.3). */
public final class CommonProducts {

    /** 판매량 내림차순, 같으면 번호 오름차순. 베스트와 같은 순서다. */
    public static final Comparator<ProductStat> BY_SALES =
            Comparator.comparingInt(ProductStat::sales30d).reversed().thenComparingLong(ProductStat::productId);

    private CommonProducts() {}

    /**
     * 한 세부 유형의 상품을 판매량 순으로 줄 세워 위에서부터 판매량을 더하고,
     * 합이 그 세부 유형 판매량 합의 share 이상이 되는 상품까지 돌려준다. 합이 0이면 빈 집합.
     */
    public static Set<Long> of(List<ProductStat> sameSubType, double share) {
        long total = sameSubType.stream().mapToLong(ProductStat::sales30d).sum();
        Set<Long> common = new HashSet<>();
        if (total == 0) {
            return common;
        }
        long acc = 0;
        for (ProductStat s : sameSubType.stream().sorted(BY_SALES).toList()) {
            common.add(s.productId());
            acc += s.sales30d();
            if (acc >= share * total) {
                break;
            }
        }
        return common;
    }
}
