package com.fitory.product.domain;

/** 바지의 실루엣. 여유 4단계인 핏과 따로 둔다. */
public enum Silhouette {
    STRAIGHT("스트레이트"),
    TAPERED("테이퍼드"),
    BOOTCUT("부츠컷"),
    BALLOON("벌룬"),
    JOGGER("조거");

    private final String displayName;

    Silhouette(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() { return displayName; }
}
