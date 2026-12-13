package com.fitory.ranking.application.product;

/** product가 모른다고 답한 variant. 다시 해도 같으므로 이벤트는 바로 DLT로 보낸다. */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(long variantId) {
        super("product에 없는 variant입니다: " + variantId);
    }
}
