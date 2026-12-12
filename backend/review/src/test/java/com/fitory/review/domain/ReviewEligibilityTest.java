package com.fitory.review.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ReviewEligibilityTest {

    private static ReviewEligibility line(int quantity) {
        return new ReviewEligibility(10, 3, 7, 5, 45, "브랜드A", "반팔티", "L", quantity,
                Instant.parse("2026-12-11T10:00:00Z"));
    }

    @Test
    void 후기가_없고_수량이_남으면_쓸_수_있다() {
        assertThat(line(2).status(false)).isEqualTo(ReviewLineStatus.WRITABLE);
    }

    @Test
    void 후기가_있으면_쓴_상태다() {
        assertThat(line(2).status(true)).isEqualTo(ReviewLineStatus.WRITTEN);
    }

    @Test
    void 부분_취소면_수량이_남아_그대로다() {
        ReviewEligibility line = line(2);
        line.cancel(1);

        assertThat(line.remainingQuantity()).isEqualTo(1);
        assertThat(line.status(true)).isEqualTo(ReviewLineStatus.WRITTEN);
    }

    @Test
    void 전부_취소되면_후기가_있어도_취소_상태다() {
        ReviewEligibility line = line(2);
        line.cancel(1);
        line.cancel(1);

        assertThat(line.remainingQuantity()).isZero();
        assertThat(line.status(true)).isEqualTo(ReviewLineStatus.CANCELLED);
        assertThat(line.status(false)).isEqualTo(ReviewLineStatus.CANCELLED);
    }

    @Test
    void 주문_수량을_넘는_취소는_주문_수량에서_멈춘다() {
        ReviewEligibility line = line(1);
        line.cancel(3);

        assertThat(line.getCancelledQuantity()).isEqualTo(1);
    }

    @Test
    void 영_이하의_취소는_받지_않는다() {
        assertThatThrownBy(() -> line(1).cancel(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
