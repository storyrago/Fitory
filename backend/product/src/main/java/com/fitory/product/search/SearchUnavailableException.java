package com.fitory.product.search;

/** 지금은 OpenSearch를 쓸 수 없다(연결 실패, 시간 초과, 429, 5xx). 나중에 다시 하면 될 수 있다. */
public class SearchUnavailableException extends RuntimeException {

    public SearchUnavailableException(String message) {
        super(message);
    }

    public SearchUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
