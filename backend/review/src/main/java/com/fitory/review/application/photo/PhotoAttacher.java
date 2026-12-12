package com.fitory.review.application.photo;

import com.fitory.review.application.ApiException;
import com.fitory.review.application.ErrorCode;
import com.fitory.review.domain.ReviewPhoto;
import com.fitory.review.domain.ReviewPhotoRepository;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 파일 키를 순서대로 후기에 붙인다. 후기 저장과 같은 트랜잭션에서만 부른다.
 * 키마다 "내가 올렸고 아직 안 붙었는가"(행 잠금), "R2에 실제로 있고 규칙 안인가"(HEAD)를 본다.
 */
@Component
public class PhotoAttacher {

    private final ReviewPhotoRepository photos;
    private final PhotoStorage storage;
    private final PhotoRules rules;

    public PhotoAttacher(ReviewPhotoRepository photos, PhotoStorage storage, PhotoRules rules) {
        this.photos = photos;
        this.storage = storage;
        this.rules = rules;
    }

    /** keys는 PhotoRules.checkKeys를 거친 목록이다. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void attach(long memberId, long reviewId, List<String> keys) {
        for (int position = 0; position < keys.size(); position++) {
            String key = keys.get(position);
            ReviewPhoto photo = photos.findByObjectKeyForUpdate(key)
                    .filter(p -> p.isAttachableBy(memberId))
                    .orElseThrow(() -> new ApiException(ErrorCode.PHOTO_NOT_OWNED));
            StoredObject stored;
            try {
                stored = storage.head(key).orElseThrow(() -> new ApiException(ErrorCode.PHOTO_NOT_UPLOADED));
            } catch (PhotoStorageUnavailableException e) {
                throw new ApiException(ErrorCode.PHOTO_STORAGE_UNAVAILABLE);
            }
            if (!rules.acceptable(stored)) {
                throw new ApiException(ErrorCode.PHOTO_NOT_UPLOADED);
            }
            photo.attach(reviewId, position);
        }
    }
}
