package com.fitory.product.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.fitory.product.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class StockRestorationServiceTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";

    @Autowired
    StockReservationService service;

    private long a;
    private long b;
    private long c;

    /** 주문 1을 a×3, b×1로 차감해 둔다. 재고 a 10→7, b 5→4. c는 차감하지 않은 옵션. */
    @BeforeEach
    void setUp() {
        long productId = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 0, "ON_SALE", AT);
        a = variant(productId, "M", 1, 10, Map.of());
        b = variant(productId, "L", 2, 5, Map.of());
        c = variant(productId, "XL", 3, 5, Map.of());
        assertThat(service.reserve(1, List.of(new ReserveLine(a, 3), new ReserveLine(b, 1))).reserved()).isTrue();
    }

    private int stock(long variantId) {
        return jdbc.sql("SELECT quantity FROM stocks WHERE variant_id = ?").param(variantId).query(Integer.class).single();
    }

    private long restorations() {
        return jdbc.sql("SELECT count(*) FROM stock_restorations").query(Long.class).single();
    }

    private static List<ReserveLine> lines(ReserveLine... lines) {
        return List.of(lines);
    }

    @Test
    void 취소_건만큼_재고를_되돌리고_기록한다() {
        boolean restored = service.restoreForCancellation(100, 1, lines(new ReserveLine(a, 2)));

        assertThat(restored).isTrue();
        assertThat(stock(a)).isEqualTo(9);
        assertThat(jdbc.sql("SELECT order_id FROM stock_restorations WHERE cancellation_id = 100")
                .query(Long.class).single()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT variant_id, quantity FROM stock_restoration_items WHERE cancellation_id = 100")
                .query().listOfRows())
                .extracting(row -> ((Number) row.get("variant_id")).longValue(),
                        row -> ((Number) row.get("quantity")).intValue())
                .containsExactly(tuple(a, 2));
    }

    @Test
    void 같은_취소_번호가_두_번_와도_한_번만_되돌린다() {
        assertThat(service.restoreForCancellation(100, 1, lines(new ReserveLine(a, 2)))).isTrue();
        assertThat(service.restoreForCancellation(100, 1, lines(new ReserveLine(a, 2)))).isFalse();

        assertThat(stock(a)).isEqualTo(9);
        assertThat(restorations()).isEqualTo(1);
    }

    @Test
    void 여러_취소_건으로_차감한_수량까지_되돌릴_수_있다() {
        service.restoreForCancellation(100, 1, lines(new ReserveLine(a, 2)));
        service.restoreForCancellation(101, 1, lines(new ReserveLine(a, 1), new ReserveLine(b, 1)));

        assertThat(stock(a)).isEqualTo(10);
        assertThat(stock(b)).isEqualTo(5);
    }

    @Test
    void 차감한_수량보다_많이_되돌릴_수_없다() {
        service.restoreForCancellation(100, 1, lines(new ReserveLine(a, 2)));

        assertThatThrownBy(() -> service.restoreForCancellation(101, 1, lines(new ReserveLine(a, 2))))
                .isInstanceOf(StockRestoreRejectedException.class);

        assertThat(stock(a)).isEqualTo(9);
        assertThat(restorations()).isEqualTo(1);
    }

    @Test
    void 차감하지_않은_옵션은_되돌릴_수_없다() {
        assertThatThrownBy(() -> service.restoreForCancellation(100, 1, lines(new ReserveLine(c, 1))))
                .isInstanceOf(StockRestoreRejectedException.class);
        assertThat(stock(c)).isEqualTo(5);
    }

    @Test
    void 차감_상태가_아니거나_기록이_없는_주문은_되돌릴_수_없다() {
        service.restore(2);

        assertThatThrownBy(() -> service.restoreForCancellation(100, 2, lines(new ReserveLine(a, 1))))
                .isInstanceOf(StockRestoreRejectedException.class);
        assertThatThrownBy(() -> service.restoreForCancellation(101, 3, lines(new ReserveLine(a, 1))))
                .isInstanceOf(StockRestoreRejectedException.class);

        assertThat(stock(a)).isEqualTo(7);
        assertThat(restorations()).isZero();
    }

    @Test
    void 수량이_0이거나_줄이_없으면_거부한다() {
        assertThatThrownBy(() -> service.restoreForCancellation(100, 1, lines(new ReserveLine(a, 0))))
                .isInstanceOf(StockRestoreRejectedException.class);
        assertThatThrownBy(() -> service.restoreForCancellation(101, 1, List.of()))
                .isInstanceOf(StockRestoreRejectedException.class);

        assertThat(stock(a)).isEqualTo(7);
        assertThat(restorations()).isZero();
    }
}
