package com.fitory.size.domain.recommend;

public enum NoDataReason {
    /** 평소 사이즈도 기준 옷도 없다. */
    NO_PROFILE,
    /** 아우터인데 아우터 기준 옷이 없다. 2-A에서 아우터는 평소 사이즈를 쓰지 않는다. */
    OUTER_NEEDS_PURCHASE,
    /** 후보는 있지만 상품과 비교할 수 있는 부위가 있는 후보가 없다. */
    NO_COMPARABLE_ITEMS
}
