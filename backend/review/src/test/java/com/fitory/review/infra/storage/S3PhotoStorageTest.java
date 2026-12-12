package com.fitory.review.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.application.photo.PresignedUpload;
import com.fitory.review.application.photo.StoredObject;
import com.fitory.review.support.IntegrationTest;
import com.fitory.review.support.TestS3;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class S3PhotoStorageTest extends IntegrationTest {

    private static String key() {
        return "reviews/3/" + UUID.randomUUID() + ".png";
    }

    private S3PhotoStorage storage() {
        return new S3PhotoStorage(s3.r2());
    }

    @Test
    void 미리_서명한_주소로_올리면_크기와_형식이_보인다() {
        String key = key();
        byte[] bytes = new byte[1234];
        PresignedUpload upload = storage().presignUpload(key, "image/png", bytes.length, Duration.ofMinutes(10));

        assertThat(TestS3.upload(upload.url(), bytes, "image/png")).isEqualTo(200);

        assertThat(storage().head(key)).contains(new StoredObject(1234, "image/png"));
    }

    @Test
    void 서명과_다른_형식으로는_올릴_수_없다() {
        String key = key();
        PresignedUpload upload = storage().presignUpload(key, "image/png", 10, Duration.ofMinutes(10));

        assertThat(TestS3.upload(upload.url(), new byte[10], "text/html")).isEqualTo(403);
        assertThat(s3.exists(key)).isFalse();
    }

    @Test
    void 서명과_다른_크기로는_올릴_수_없다() {
        String key = key();
        PresignedUpload upload = storage().presignUpload(key, "image/png", 10, Duration.ofMinutes(10));

        assertThat(TestS3.upload(upload.url(), new byte[11], "image/png")).isEqualTo(403);
        assertThat(s3.exists(key)).isFalse();
    }

    @Test
    void 없는_파일은_빈_값이고_지우면_없어진다() {
        String key = key();
        assertThat(storage().head(key)).isEmpty();

        s3.put(key, new byte[5], "image/png");
        storage().delete(key);

        assertThat(s3.exists(key)).isFalse();
        storage().delete(key);
    }

    @Test
    void 공개_주소는_설정한_주소_뒤에_키를_붙인다() {
        assertThat(storage().publicUrl("reviews/3/a.png")).isEqualTo(TestS3.PUBLIC_BASE_URL + "/reviews/3/a.png");
    }
}
