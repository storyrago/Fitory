package com.fitory.ranking.application.review;

/** review가 응답하지 않거나 응답 형식이 어긋났다. */
public class ReviewUnavailableException extends RuntimeException {

    public ReviewUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
