package com.fitory.product.domain;

import java.util.Arrays;
import java.util.Optional;

public enum Category {
    TOP("상의"), OUTER("아우터"), BOTTOM("하의");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() { return displayName; }

    public static Optional<Category> from(String value) {
        return Arrays.stream(values()).filter(c -> c.name().equals(value)).findFirst();
    }
}
