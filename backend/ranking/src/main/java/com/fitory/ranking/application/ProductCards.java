package com.fitory.ranking.application;

import com.fitory.ranking.application.product.ProductCard;
import com.fitory.ranking.application.product.ProductUnavailableException;
import com.fitory.ranking.infra.client.ProductClient;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** 응답에 넣을 카드를 product에서 받는다. 받지 못하면 503 PRODUCT_UNAVAILABLE. */
@Component
public class ProductCards {

    private final ProductClient products;

    public ProductCards(ProductClient products) {
        this.products = products;
    }

    /** 번호 → 카드. 판매가 멈춘 상품은 빠져 있다. */
    public Map<Long, ProductCard> fetch(List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        try {
            return products.cards(ids).stream()
                    .collect(Collectors.toMap(ProductCard::id, Function.identity(), (a, b) -> a));
        } catch (ProductUnavailableException e) {
            throw new ApiException(ErrorCode.PRODUCT_UNAVAILABLE);
        }
    }
}
