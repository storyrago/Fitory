package com.fitory.size.domain.recommend;

public enum RecommendationStatus {
    RECOMMENDED,
    CLOSE,
    /** 가장 큰 사이즈도 작다. */
    TOO_SMALL,
    /** 가장 작은 사이즈도 크다. */
    TOO_LARGE,
    /** 사이즈가 하나뿐인 상품(FREE). 판정 없이 cm 차이만 준다. */
    SINGLE_SIZE,
    NO_DATA,
    LOGIN_REQUIRED
}
