package com.fitory.review.api;

import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.support.IntegrationTest;
import com.fitory.review.support.TestClient;
import com.fitory.review.support.TestClient.Res;
import com.fitory.review.support.TestS3;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReviewPhotoApiTest extends IntegrationTest {

    private static final String TEXT = "사진과 같이 남기는 후기입니다";

    private static Map<String, Object> body(long orderLineId, String fit, List<String> keys) {
        Map<String, Object> m = new HashMap<>();
        m.put("orderLineId", orderLineId);
        m.put("rating", 5);
        m.put("content", TEXT);
        m.put("fit", fit);
        m.put("photoKeys", keys);
        return m;
    }

    private static Map<String, Object> edit(List<String> keys) {
        Map<String, Object> m = new HashMap<>();
        m.put("rating", 5);
        m.put("content", TEXT);
        m.put("photoKeys", keys);
        return m;
    }

    /** 업로드 주소를 받아 MinIO에 올리고 파일 키를 돌려준다. */
    private String uploadPhoto(TestClient client) {
        Res r = client.post("/api/reviews/photo-uploads", Map.of("contentType", "image/png", "size", 10));
        assertThat(r.status()).isEqualTo(201);
        assertThat(TestS3.upload(r.body().get("uploadUrl").asString(), new byte[10], "image/png")).isEqualTo(200);
        return r.body().get("objectKey").asString();
    }

    /** 업로드 주소만 받고 올리지 않는다. */
    private String reservePhoto(TestClient client) {
        return client.post("/api/reviews/photo-uploads", Map.of("contentType", "image/png", "size", 10))
                .body().get("objectKey").asString();
    }

    private long line() {
        long line = nextId();
        insertEligibility(jdbc, 3, 7, line, 1);
        return line;
    }

    private long reviewCount() {
        return jdbc.sql("SELECT count(*) FROM reviews").query(Long.class).single();
    }

    @Test
    void 올린_사진을_순서대로_붙이고_공개_주소를_준다() {
        TestClient me = clientFor(3);
        String first = uploadPhoto(me);
        String second = uploadPhoto(me);

        Res r = me.post("/api/reviews", body(line(), "GOOD", List.of(second, first)));

        assertThat(r.status()).isEqualTo(201);
        assertThat(r.body().get("photos").get(0).get("objectKey").asString()).isEqualTo(second);
        assertThat(r.body().get("photos").get(0).get("url").asString()).isEqualTo(TestS3.PUBLIC_BASE_URL + "/" + second);
        assertThat(r.body().get("photos").get(1).get("objectKey").asString()).isEqualTo(first);
    }

    @Test
    void 올리지_않은_키로_저장하면_400이고_후기도_이벤트도_없다() {
        TestClient me = clientFor(3);
        String key = reservePhoto(me);

        Res r = me.post("/api/reviews", body(line(), "GOOD", List.of(key)));

        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("PHOTO_NOT_UPLOADED");
        assertThat(reviewCount()).isZero();
        assertThat(jdbc.sql("SELECT count(*) FROM review_outbox").query(Long.class).single()).isZero();
    }

    @Test
    void 남의_키나_이미_붙은_키나_없는_키는_400이다() {
        String othersKey = uploadPhoto(clientFor(4));
        TestClient me = clientFor(3);
        String mine = uploadPhoto(me);
        me.post("/api/reviews", body(line(), null, List.of(mine)));

        Res others = me.post("/api/reviews", body(line(), null, List.of(othersKey)));
        Res attached = me.post("/api/reviews", body(line(), null, List.of(mine)));
        Res unknown = me.post("/api/reviews", body(line(), null, List.of("reviews/3/none.png")));

        assertThat(others.status()).isEqualTo(400);
        assertThat(others.body().get("code").asString()).isEqualTo("PHOTO_NOT_OWNED");
        assertThat(attached.body().get("code").asString()).isEqualTo("PHOTO_NOT_OWNED");
        assertThat(unknown.body().get("code").asString()).isEqualTo("PHOTO_NOT_OWNED");
        assertThat(reviewCount()).isEqualTo(1);
    }

    @Test
    void 규칙보다_큰_파일이_올라가_있으면_400이다() {
        TestClient me = clientFor(3);
        String key = reservePhoto(me);
        // 서명을 거치지 않고 저장소에 직접 큰 파일을 넣는다(서명이 뚫린 경우를 흉내 낸다)
        s3.put(key, new byte[5 * 1024 * 1024 + 1], "image/png");

        Res r = me.post("/api/reviews", body(line(), null, List.of(key)));

        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("code").asString()).isEqualTo("PHOTO_NOT_UPLOADED");
    }

    @Test
    void 사진은_세_장까지다() {
        TestClient me = clientFor(3);
        List<String> keys = List.of(uploadPhoto(me), uploadPhoto(me), uploadPhoto(me), uploadPhoto(me));

        Res r = me.post("/api/reviews", body(line(), null, keys));

        assertThat(r.status()).isEqualTo(400);
        assertThat(r.body().get("fieldErrors").get(0).get("field").asString()).isEqualTo("photoKeys");
    }

    @Test
    void 고치며_뺀_사진은_떨어진_사진이_되고_남긴_사진은_순서가_바뀐다() {
        TestClient me = clientFor(3);
        String a = uploadPhoto(me);
        String b = uploadPhoto(me);
        String c = uploadPhoto(me);
        long id = me.post("/api/reviews", body(line(), null, List.of(a, b))).body().get("id").asLong();

        Res r = me.put("/api/reviews/" + id, edit(List.of(c, a)));

        assertThat(r.status()).isEqualTo(200);
        assertThat(r.body().get("photos").get(0).get("objectKey").asString()).isEqualTo(c);
        assertThat(r.body().get("photos").get(1).get("objectKey").asString()).isEqualTo(a);
        assertThat(jdbc.sql("SELECT review_id IS NULL FROM review_photos WHERE object_key = ?").param(b)
                .query(Boolean.class).single()).isTrue();
    }

    @Test
    void 저장소에_닿지_않으면_사진_있는_저장은_503이고_사진_없는_저장은_된다() {
        TestClient me = clientFor(3);
        String key = uploadPhoto(me);
        photoStorage.down(true);

        Res withPhoto = me.post("/api/reviews", body(line(), "GOOD", List.of(key)));
        Res withoutPhoto = me.post("/api/reviews", body(line(), "GOOD", List.of()));

        assertThat(withPhoto.status()).isEqualTo(503);
        assertThat(withPhoto.body().get("code").asString()).isEqualTo("PHOTO_STORAGE_UNAVAILABLE");
        assertThat(withoutPhoto.status()).isEqualTo(201);
        assertThat(reviewCount()).isEqualTo(1);
    }
}
