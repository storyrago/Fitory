package com.fitory.review.infra.storage;

import com.fitory.review.application.photo.PhotoStorage;
import com.fitory.review.application.photo.PhotoStorageUnavailableException;
import com.fitory.review.application.photo.PresignedUpload;
import com.fitory.review.application.photo.StoredObject;
import java.time.Duration;
import java.util.Optional;

/** R2 설정이 비었을 때. 사진 없는 후기는 그대로 동작하고, 사진을 다루는 요청만 503이 된다. */
public class UnconfiguredPhotoStorage implements PhotoStorage {

    @Override
    public PresignedUpload presignUpload(String objectKey, String contentType, long size, Duration ttl) {
        throw unavailable();
    }

    @Override
    public Optional<StoredObject> head(String objectKey) {
        throw unavailable();
    }

    @Override
    public void delete(String objectKey) {
        throw unavailable();
    }

    /** 설정을 지운 뒤 남은 사진은 주소를 만들 수 없다. 키를 그대로 준다. */
    @Override
    public String publicUrl(String objectKey) {
        return objectKey;
    }

    private static PhotoStorageUnavailableException unavailable() {
        return new PhotoStorageUnavailableException("R2 설정이 비어 있어 사진을 다룰 수 없습니다", null);
    }
}
