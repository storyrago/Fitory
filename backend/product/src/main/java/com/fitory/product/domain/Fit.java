package com.fitory.product.domain;

/** 핏은 여유 4단계다. 바지는 같은 값을 다른 이름으로 보여 주고, 실루엣과 함께 표시한다. */
public enum Fit {
    SLIM("슬림", "슬림"),
    REGULAR("레귤러", "레귤러"),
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

    /** 바지는 "세미와이드 · 테이퍼드"처럼 핏과 실루엣을 함께 보여 준다. 실루엣이 없으면 핏 이름만 돌려준다. */
    public String displayName(Category category, Silhouette silhouette) {
        String name = displayName(category);
        return silhouette == null ? name : name + " · " + silhouette.displayName();
    }
}
