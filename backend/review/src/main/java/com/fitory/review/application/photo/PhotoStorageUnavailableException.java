package com.fitory.review.application.photo;

/** R2 설정이 비었거나 R2가 응답하지 않는다. API는 503 PHOTO_STORAGE_UNAVAILABLE로 답한다. */
public class PhotoStorageUnavailableException extends RuntimeException {

    public PhotoStorageUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
