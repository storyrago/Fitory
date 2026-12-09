package com.fitory.size.application.product;

/** product가 그 번호를 모른다(404). */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(long id) {
        super("product에 없는 번호입니다: " + id);
    }
}
