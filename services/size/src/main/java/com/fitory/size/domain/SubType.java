package com.fitory.size.domain;

public enum SubType {
    SHORT_SLEEVE_TEE(Category.TOP),
    LONG_SLEEVE_TEE(Category.TOP),
    SHIRT(Category.TOP),
    SWEATSHIRT(Category.TOP),
    HOODIE(Category.TOP),
    KNIT(Category.TOP),
    JACKET(Category.OUTER),
    COAT(Category.OUTER),
    PADDING(Category.OUTER),
    JUMPER(Category.OUTER),
    CARDIGAN(Category.OUTER),
    VEST(Category.OUTER),
    DENIM(Category.BOTTOM),
    SLACKS(Category.BOTTOM),
    COTTON_PANTS(Category.BOTTOM),
    TRAINING_PANTS(Category.BOTTOM),
    SHORTS(Category.BOTTOM);

    private final Category category;

    SubType(Category category) {
        this.category = category;
    }

    public Category category() {
        return category;
    }
}
