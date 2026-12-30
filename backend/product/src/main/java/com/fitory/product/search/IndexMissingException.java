package com.fitory.product.search;

/** 인덱스나 별칭이 없다. 다시 해도 소용없고 전체 재색인이 끝나야 풀린다. */
public class IndexMissingException extends SearchUnavailableException {

    public IndexMissingException(String message) {
        super(message);
    }

    public IndexMissingException(String message, Throwable cause) {
        super(message, cause);
    }
}
