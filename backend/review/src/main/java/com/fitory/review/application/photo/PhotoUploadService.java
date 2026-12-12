package com.fitory.review.application.photo;

import com.fitory.review.application.ApiException;
import com.fitory.review.application.ErrorCode;
import com.fitory.review.application.ReviewProperties;
import com.fitory.review.domain.ReviewPhoto;
import com.fitory.review.domain.ReviewPhotoRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 사진 한 장의 업로드 주소를 준다. 후기 번호 없이 행을 남겨, 후기 저장 때 "내가 올린 키"인지 확인할 수 있게 한다. */
@Service
public class PhotoUploadService {

    private final PhotoRules rules;
    private final PhotoStorage storage;
    private final ReviewPhotoRepository photos;
    private final ReviewProperties props;
    private final Clock clock;

    public PhotoUploadService(PhotoRules rules, PhotoStorage storage, ReviewPhotoRepository photos,
                              ReviewProperties props, Clock clock) {
        this.rules = rules;
        this.storage = storage;
        this.photos = photos;
        this.props = props;
        this.clock = clock;
    }

    @Transactional
    public PhotoUploadView start(long memberId, String contentType, long size) {
        rules.checkUpload(contentType, size);
        String objectKey = rules.newObjectKey(memberId, contentType);
        PresignedUpload upload;
        try {
            upload = storage.presignUpload(objectKey, contentType, size, props.photo().uploadUrlTtl());
        } catch (PhotoStorageUnavailableException e) {
            throw new ApiException(ErrorCode.PHOTO_STORAGE_UNAVAILABLE);
        }
        photos.save(new ReviewPhoto(memberId, objectKey, clock.instant()));
        return new PhotoUploadView(objectKey, upload.url(), upload.expiresAt());
    }
}
