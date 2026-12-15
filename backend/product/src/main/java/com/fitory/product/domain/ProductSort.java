package com.fitory.product.domain;

import java.util.Arrays;
import java.util.Optional;

public enum ProductSort {
    LATEST("latest"), PRICE_ASC("price_asc"), PRICE_DESC("price_desc"), DISCOUNT_DESC("discount_desc"),
    /** 최근 30일(오늘 포함) 판매량. 베스트와 같은 숫자다. */
    SALES_DESC("sales_desc"),
    /** 검색어와 맞는 정도(ts_rank). 검색어가 있을 때만 쓴다. */
    RELEVANCE("relevance"),
    /** 보정 평점. 후기가 없는 상품은 전체 평균(C)으로 친다. */
    RATING_DESC("rating_desc"),
    /** 지금 찜해 둔 사람 수. */
    WISH_DESC("wish_desc");

    private final String param;

    ProductSort(String param) {
        this.param = param;
    }

    public static Optional<ProductSort> fromParam(String value) {
        return Arrays.stream(values()).filter(s -> s.param.equals(value)).findFirst();
    }
}
