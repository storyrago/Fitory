package com.fitory.review.support;

import com.fitory.review.application.photo.PhotoStorage;
import com.fitory.review.application.photo.PhotoStorageUnavailableException;
import com.fitory.review.application.photo.PresignedUpload;
import com.fitory.review.application.photo.StoredObject;
import java.time.Duration;
import java.util.Optional;

/** MinIO를 쓰는 실제 저장소를 감싼다. down(true)이면 R2가 응답하지 않는 것처럼 모든 요청이 실패한다. */
public class SwitchablePhotoStorage implements PhotoStorage {

    private final PhotoStorage real;
    private volatile boolean down;

    public SwitchablePhotoStorage(PhotoStorage real) {
        this.real = real;
    }

    public void down(boolean down) {
        this.down = down;
    }

    @Override
    public PresignedUpload presignUpload(String objectKey, String contentType, long size, Duration ttl) {
        check();
        return real.presignUpload(objectKey, contentType, size, ttl);
    }

    @Override
    public Optional<StoredObject> head(String objectKey) {
        check();
        return real.head(objectKey);
    }

    @Override
    public void delete(String objectKey) {
        check();
        real.delete(objectKey);
    }

    @Override
    public String publicUrl(String objectKey) {
        return real.publicUrl(objectKey);
    }

    private void check() {
        if (down) {
            throw new PhotoStorageUnavailableException("R2가 응답하지 않습니다(테스트)", null);
        }
    }
}
