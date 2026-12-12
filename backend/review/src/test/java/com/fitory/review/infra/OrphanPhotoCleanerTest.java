package com.fitory.review.infra;

import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.insertReview;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.review.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OrphanPhotoCleanerTest extends IntegrationTest {

    @Autowired
    OrphanPhotoCleaner cleaner;

    /** 저장소에 파일을 넣고, hoursAgo시간 전에 만든 사진 행을 넣는다. reviewId가 null이면 떨어진 사진. */
    private String photo(Long reviewId, int hoursAgo) {
        String key = "reviews/3/" + UUID.randomUUID() + ".png";
        s3.put(key, new byte[5], "image/png");
        jdbc.sql("""
                INSERT INTO review_photos (review_id, member_id, object_key, position, created_at)
                VALUES (?, 3, ?, ?, now() - make_interval(hours => ?))""")
                .params(reviewId, key, reviewId == null ? null : 0, hoursAgo).update();
        return key;
    }

    private boolean rowExists(String key) {
        return jdbc.sql("SELECT count(*) FROM review_photos WHERE object_key = ?").param(key)
                .query(Long.class).single() == 1;
    }

    @Test
    void 하루가_지난_떨어진_사진만_저장소와_DB에서_지운다() {
        long line = nextId();
        insertEligibility(jdbc, 3, 7, line, 1);
        long reviewId = insertReview(jdbc, 3, line, null, false);
        String oldOrphan = photo(null, 25);
        String freshOrphan = photo(null, 1);
        String oldAttached = photo(reviewId, 48);

        assertThat(cleaner.cleanOnce()).isEqualTo(1);

        assertThat(s3.exists(oldOrphan)).isFalse();
        assertThat(rowExists(oldOrphan)).isFalse();
        assertThat(s3.exists(freshOrphan)).isTrue();
        assertThat(rowExists(freshOrphan)).isTrue();
        assertThat(s3.exists(oldAttached)).isTrue();
        assertThat(rowExists(oldAttached)).isTrue();
    }

    @Test
    void 저장소_삭제가_실패하면_행을_남기고_다음에_다시_한다() {
        String orphan = photo(null, 25);
        photoStorage.down(true);

        assertThat(cleaner.cleanOnce()).isZero();
        assertThat(rowExists(orphan)).isTrue();

        photoStorage.down(false);
        assertThat(cleaner.cleanOnce()).isEqualTo(1);
        assertThat(rowExists(orphan)).isFalse();
    }
}
