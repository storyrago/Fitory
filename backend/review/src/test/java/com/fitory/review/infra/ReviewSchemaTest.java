package com.fitory.review.infra;

import static com.fitory.review.support.ReviewTestData.insertEligibility;
import static com.fitory.review.support.ReviewTestData.insertReview;
import static com.fitory.review.support.ReviewTestData.nextId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitory.review.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class ReviewSchemaTest extends IntegrationTest {

    @Test
    void 주문_줄_하나에_후기는_하나다() {
        long line = nextId();
        insertEligibility(jdbc, 3, 7, line, 1);
        insertReview(jdbc, 3, line, null, false);

        assertThatThrownBy(() -> insertReview(jdbc, 3, line, null, false))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 자격_없는_줄에는_후기를_넣을_수_없다() {
        assertThatThrownBy(() -> insertReview(jdbc, 3, nextId(), null, false))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void 후기를_지우면_사진은_떨어진_사진이_된다() {
        long line = nextId();
        insertEligibility(jdbc, 3, 7, line, 1);
        long reviewId = insertReview(jdbc, 3, line, "GOOD", false);
        jdbc.sql("""
                INSERT INTO review_photos (review_id, member_id, object_key, position, created_at)
                VALUES (?, 3, 'reviews/3/a.jpg', 0, now())""").param(reviewId).update();

        jdbc.sql("DELETE FROM reviews WHERE id = ?").param(reviewId).update();

        assertThat(jdbc.sql("SELECT count(*) FROM review_photos WHERE review_id IS NULL AND object_key = 'reviews/3/a.jpg'")
                .query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void 없는_핏_값과_범위_밖_별점은_DB가_거부한다() {
        long line = nextId();
        insertEligibility(jdbc, 3, 7, line, 1);

        assertThatThrownBy(() -> insertReview(jdbc, 3, line, "HUGE", false))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.sql("""
                INSERT INTO reviews (order_line_id, member_id, product_id, size_label, author_name_masked, rating,
                                     content, created_at, updated_at)
                VALUES (?, 3, 5, 'L', '김*수', 6, '열 글자가 넘는 후기입니다', now(), now())""").param(line).update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
