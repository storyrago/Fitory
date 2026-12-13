package com.fitory.ranking.application.product;

/** product가 응답하지 않거나(연결 실패, 시간 초과, 오류 응답) 응답 형식이 어긋났다. */
public class ProductUnavailableException extends RuntimeException {

    public ProductUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
