package com.fitory.product.domain;

import java.util.Arrays;
import java.util.Optional;

public enum ProductSort {
    LATEST("latest"), PRICE_ASC("price_asc"), PRICE_DESC("price_desc"), DISCOUNT_DESC("discount_desc"),
    /** 최근 30일(오늘 포함) 판매량. 베스트와 같은 숫자다. */
    SALES_DESC("sales_desc");

    private final String param;

    ProductSort(String param) {
        this.param = param;
    }

    public static Optional<ProductSort> fromParam(String value) {
        return Arrays.stream(values()).filter(s -> s.param.equals(value)).findFirst();
    }
}
