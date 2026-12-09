package com.fitory.product.domain;

import java.util.Arrays;
import java.util.Optional;

public enum ProductSort {
    LATEST("latest"), PRICE_ASC("price_asc"), PRICE_DESC("price_desc"), DISCOUNT_DESC("discount_desc");

    private final String param;

    ProductSort(String param) {
        this.param = param;
    }

    public static Optional<ProductSort> fromParam(String value) {
        return Arrays.stream(values()).filter(s -> s.param.equals(value)).findFirst();
    }
}
