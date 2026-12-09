package com.fitory.size.application.product;

/** product가 오류를 줬거나, 늦었거나, 응답을 읽을 수 없다. 다시 시도하면 될 수도 있다. */
public class ProductUnavailableException extends RuntimeException {

    public ProductUnavailableException(String message) {
        super(message);
    }

    public ProductUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
