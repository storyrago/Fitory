package com.fitory.size.domain;

/** 평소 사이즈 표기. 한국 표기만 받는다. */
public enum SizeSystem {
    KR_TOP_LETTER(Category.TOP),
    KR_TOP_NUMBER(Category.TOP),
    KR_BOTTOM_LETTER(Category.BOTTOM),
    KR_BOTTOM_INCH(Category.BOTTOM);

    private final Category category;

    SizeSystem(Category category) {
        this.category = category;
    }

    /** 이 표기를 쓰는 카테고리. 상의 표기는 TOP, 바지 표기는 BOTTOM. */
    public Category category() {
        return category;
    }
}
