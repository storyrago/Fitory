package com.fitory.review.application.product;

/** product가 없다고 답한 variant(404). 다시 해도 같으므로 이벤트는 바로 DLT로 보낸다. */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(long variantId) {
        super("product에 없는 variant입니다: " + variantId);
    }
}
