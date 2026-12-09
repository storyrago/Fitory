package com.fitory.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderCancellationTest {

    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-01T00:00:05Z");
    private static final Instant T2 = Instant.parse("2026-12-01T00:00:10Z");

    private static OrderCancellation requested() {
        return OrderCancellation.request(1, 7, List.of(new CancellationLine(11, 101, 2)),
                CancelReason.CHANGED_MIND, null, new RefundQuote(30000, 27000, true), T0);
    }

    @Test
    void K1_신청하면_REQUESTED이고_워크플로는_아직_시작하지_않았다() {
        OrderCancellation c = requested();

        assertThat(c.getStatus()).isEqualTo(CancellationStatus.REQUESTED);
        assertThat(c.isRequested()).isTrue();
        assertThat(c.isInProgress()).isTrue();
        assertThat(c.isWorkflowStarted()).isFalse();
        assertThat(c.getRequestedAt()).isEqualTo(T0);
        assertThat(c.getDecidedAt()).isNull();
        assertThat(c.getOrderId()).isEqualTo(1L);
        assertThat(c.getMemberId()).isEqualTo(7L);
        assertThat(c.getReasonCode()).isEqualTo(CancelReason.CHANGED_MIND);
        assertThat(c.getReasonDetail()).isNull();
        assertThat(c.getRefundAmount()).isEqualTo(27000);
        assertThat(c.isShippingFeeDeducted()).isTrue();
        assertThat(c.getLines()).singleElement().satisfies(l -> {
            assertThat(l.getOrderLineId()).isEqualTo(11L);
            assertThat(l.getVariantId()).isEqualTo(101L);
            assertThat(l.getQuantity()).isEqualTo(2);
        });
    }

    @Test
    void K2_승인하면_APPROVED이고_결정_시각을_남긴다() {
        OrderCancellation c = requested();

        c.approve(T1);

        assertThat(c.getStatus()).isEqualTo(CancellationStatus.APPROVED);
        assertThat(c.isInProgress()).isTrue();
        assertThat(c.getDecidedAt()).isEqualTo(T1);
    }

    @Test
    void K3_거절하면_사유와_결정_시각을_남긴다() {
        OrderCancellation c = requested();

        c.reject("재고 이동 중", T1);

        assertThat(c.getStatus()).isEqualTo(CancellationStatus.REJECTED);
        assertThat(c.isInProgress()).isFalse();
        assertThat(c.getRejectReason()).isEqualTo("재고 이동 중");
        assertThat(c.getDecidedAt()).isEqualTo(T1);
    }

    @Test
    void K4_철회하면_WITHDRAWN이다() {
        OrderCancellation c = requested();

        c.withdraw(T1);

        assertThat(c.getStatus()).isEqualTo(CancellationStatus.WITHDRAWN);
        assertThat(c.isInProgress()).isFalse();
        assertThat(c.getDecidedAt()).isEqualTo(T1);
    }

    @Test
    void K5_이미_결정된_취소는_다시_결정할_수_없다() {
        OrderCancellation c = requested();
        c.approve(T1);

        assertThatThrownBy(() -> c.approve(T2)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> c.reject("사유", T2)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> c.withdraw(T2)).isInstanceOf(IllegalStateException.class);
        assertThat(c.getStatus()).isEqualTo(CancellationStatus.APPROVED);
        assertThat(c.getDecidedAt()).isEqualTo(T1);
    }

    @Test
    void K6_완료는_한_번만_바꾸고_두_번째는_아무것도_하지_않는다() {
        OrderCancellation c = requested();
        c.approve(T1);

        assertThat(c.complete(T2)).isTrue();
        assertThat(c.complete(T2)).isFalse();
        assertThat(c.getStatus()).isEqualTo(CancellationStatus.COMPLETED);
        assertThat(c.isInProgress()).isFalse();
        assertThat(c.getCompletedAt()).isEqualTo(T2);
    }

    @Test
    void K7_승인하지_않은_취소는_완료할_수_없다() {
        OrderCancellation c = requested();

        assertThatThrownBy(() -> c.complete(T1)).isInstanceOf(IllegalStateException.class);
        assertThat(c.getStatus()).isEqualTo(CancellationStatus.REQUESTED);
    }
}
