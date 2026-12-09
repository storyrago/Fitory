package com.fitory.size.domain.recommend;

public enum NoDataReason {
    /** 평소 사이즈도 기준 옷도 없다. 아우터는 상의 기준 옷과 상의 평소 사이즈도 없다. */
    NO_PROFILE,
    /** 후보는 있지만 상품과 비교할 수 있는 부위가 있는 후보가 없다. */
    NO_COMPARABLE_ITEMS
}
