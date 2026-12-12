package com.fitory.review.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.support.IntegrationTest;
import com.fitory.review.support.TestClient.Res;
import com.fitory.review.support.TestS3;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PhotoUploadApiTest extends IntegrationTest {

    private long photoRows() {
        return jdbc.sql("SELECT count(*) FROM review_photos").query(Long.class).single();
    }

    @Test
    void 업로드_주소를_받아_올리면_후기_없는_사진_행이_생긴다() {
        Res r = clientFor(3).post("/api/reviews/photo-uploads", Map.of("contentType", "image/jpeg", "size", 100));

        assertThat(r.status()).isEqualTo(201);
        String key = r.body().get("objectKey").asString();
        assertThat(key).matches("reviews/3/[0-9a-f-]{36}\\.jpg");
        assertThat(r.body().get("expiresAt").asString()).isNotBlank();
        assertThat(TestS3.upload(r.body().get("uploadUrl").asString(), new byte[100], "image/jpeg")).isEqualTo(200);
        assertThat(jdbc.sql("SELECT count(*) FROM review_photos WHERE object_key = ? AND member_id = 3 AND review_id IS NULL")
                .param(key).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void 허용하지_않는_형식과_크기는_400이다() {
        Res gif = clientFor(3).post("/api/reviews/photo-uploads", Map.of("contentType", "image/gif", "size", 100));
        Res big = clientFor(3).post("/api/reviews/photo-uploads",
                Map.of("contentType", "image/png", "size", 5L * 1024 * 1024 + 1));
        Res empty = clientFor(3).post("/api/reviews/photo-uploads", Map.of("contentType", "image/png"));

        assertThat(gif.status()).isEqualTo(400);
        assertThat(gif.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("contentType");
        assertThat(big.status()).isEqualTo(400);
        assertThat(big.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("size");
        assertThat(empty.status()).isEqualTo(400);
        assertThat(photoRows()).isZero();
    }

    @Test
    void 저장소에_닿지_않으면_503이고_행을_남기지_않는다() {
        photoStorage.down(true);

        Res r = clientFor(3).post("/api/reviews/photo-uploads", Map.of("contentType", "image/jpeg", "size", 100));

        assertThat(r.status()).isEqualTo(503);
        assertThat(r.body().get("code").asString()).isEqualTo("PHOTO_STORAGE_UNAVAILABLE");
        assertThat(photoRows()).isZero();
    }
}
