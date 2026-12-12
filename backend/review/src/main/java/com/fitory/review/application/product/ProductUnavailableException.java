package com.fitory.review.application.product;

/** product가 응답하지 않거나(연결 실패, 시간 초과, 5xx) 응답 형식이 어긋났다. 살아날 때까지 다시 한다. */
public class ProductUnavailableException extends RuntimeException {

    public ProductUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
