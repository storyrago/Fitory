package com.fitory.review.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.review.application.ReviewProperties;
import com.fitory.review.application.photo.PhotoStorage;
import com.fitory.review.application.photo.PhotoStorageUnavailableException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class PhotoStorageConfigTest {

    @Test
    void 값이_하나라도_비면_사진_요청을_막는_구현이다() {
        PhotoStorage storage = PhotoStorageConfig.create(
                new ReviewProperties.R2("https://r2.example.com", "auto", "bucket", "key", "", "https://photos.example.com"));

        assertThat(storage).isInstanceOf(UnconfiguredPhotoStorage.class);
        assertThatThrownBy(() -> storage.presignUpload("reviews/3/a.jpg", "image/jpeg", 10, Duration.ofMinutes(10)))
                .isInstanceOf(PhotoStorageUnavailableException.class);
        assertThatThrownBy(() -> storage.head("reviews/3/a.jpg")).isInstanceOf(PhotoStorageUnavailableException.class);
    }

    @Test
    void 값이_모두_있으면_S3_구현이다() {
        PhotoStorage storage = PhotoStorageConfig.create(new ReviewProperties.R2("https://r2.example.com", "auto",
                "bucket", "key", "secret", "https://photos.example.com/"));

        assertThat(storage).isInstanceOf(S3PhotoStorage.class);
        assertThat(storage.publicUrl("reviews/3/a.jpg")).isEqualTo("https://photos.example.com/reviews/3/a.jpg");
    }
}
