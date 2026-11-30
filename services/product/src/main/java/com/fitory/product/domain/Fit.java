package com.fitory.product.domain;

/** 단계 구성은 2단계에서 추천 방식과 함께 확정한다. */
public enum Fit {
    SLIM("슬림", "슬림"),
    REGULAR("레귤러", "스트레이트"),
    SEMI_OVER("세미오버", "세미와이드"),
    OVER("오버", "와이드");

    private final String upperName;
    private final String bottomName;

    Fit(String upperName, String bottomName) {
        this.upperName = upperName;
        this.bottomName = bottomName;
    }

    public String displayName(Category category) {
        return category == Category.BOTTOM ? bottomName : upperName;
    }
}
