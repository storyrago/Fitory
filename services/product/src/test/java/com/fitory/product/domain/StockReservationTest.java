package com.fitory.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

class StockReservationTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    private StockReservation reservation(ReservationStatus status) {
        StockReservation r = BeanUtils.instantiateClass(StockReservation.class);
        ReflectionTestUtils.setField(r, "orderId", 1L);
        ReflectionTestUtils.setField(r, "status", status);
        ReflectionTestUtils.setField(r, "createdAt", NOW);
        ReflectionTestUtils.setField(r, "updatedAt", NOW);
        return r;
    }

    @Test
    void 차감한_품목은_한_번만_기록한다() {
        StockReservation r = reservation(ReservationStatus.DEDUCTED);
        r.addLines(List.of(new ReservedLine(10L, 2), new ReservedLine(11L, 1)));
        assertThat(r.getLines()).extracting(ReservedLine::getVariantId, ReservedLine::getQuantity)
                .containsExactly(tuple(10L, 2), tuple(11L, 1));

        assertThatThrownBy(() -> r.addLines(List.of(new ReservedLine(12L, 1))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(r.getLines()).hasSize(2);
    }

    @Test
    void 재고_부족_기록에는_품목을_넣거나_복구할_수_없다() {
        StockReservation r = reservation(ReservationStatus.OUT_OF_STOCK);
        assertThatThrownBy(() -> r.addLines(List.of(new ReservedLine(10L, 1))))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> r.markRestored(NOW)).isInstanceOf(IllegalStateException.class);
        assertThat(r.getStatus()).isEqualTo(ReservationStatus.OUT_OF_STOCK);
    }

    @Test
    void 차감한_기록을_복구하면_RESTORED가_된다() {
        StockReservation r = reservation(ReservationStatus.DEDUCTED);
        Instant later = NOW.plusSeconds(60);
        r.markRestored(later);
        assertThat(r.getStatus()).isEqualTo(ReservationStatus.RESTORED);
        assertThat(r.getUpdatedAt()).isEqualTo(later);
        assertThatThrownBy(() -> r.markRestored(later)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 상태별로_차감_여부와_복구_필요_여부가_정해진다() {
        assertState(ReservationStatus.DEDUCTED, true, true);
        assertState(ReservationStatus.RESTORED, true, false);
        assertState(ReservationStatus.OUT_OF_STOCK, false, false);
        assertState(ReservationStatus.CANCELLED_BEFORE_DEDUCT, false, false);
    }

    private void assertState(ReservationStatus status, boolean reserved, boolean needsRestore) {
        StockReservation r = reservation(status);
        assertThat(r.isReserved()).as("%s isReserved", status).isEqualTo(reserved);
        assertThat(r.needsRestore()).as("%s needsRestore", status).isEqualTo(needsRestore);
    }
}
