package com.fitory.product.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitory.product.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class StockReservationServiceTest extends IntegrationTest {

    private static final String AT = "2026-01-01T00:00:00Z";
    private static final long MISSING_VARIANT = 999999L;

    @Autowired
    StockReservationService service;

    private long productId;
    private int sortOrder;

    @BeforeEach
    void setUp() {
        productId = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 0, "ON_SALE", AT);
    }

    private long option(String label, int quantity) {
        return variant(productId, label, ++sortOrder, quantity, Map.of());
    }

    private int stock(long variantId) {
        return jdbc.sql("SELECT quantity FROM stocks WHERE variant_id = ?").param(variantId).query(Integer.class).single();
    }

    private String status(long orderId) {
        return jdbc.sql("SELECT status FROM stock_reservations WHERE order_id = ?").param(orderId).query(String.class).single();
    }

    private List<Map<String, Object>> items(long orderId) {
        return jdbc.sql("SELECT variant_id, quantity FROM stock_reservation_items WHERE order_id = ? ORDER BY variant_id")
                .param(orderId).query().listOfRows();
    }

    @Test
    void 모든_품목을_뺄_수_있으면_차감하고_기록한다() {
        long a = option("M", 10);
        long b = option("L", 5);

        ReserveOutcome outcome = service.reserve(1, List.of(new ReserveLine(a, 2), new ReserveLine(b, 1)));

        assertThat(outcome.reserved()).isTrue();
        assertThat(outcome.shortVariantIds()).isEmpty();
        assertThat(stock(a)).isEqualTo(8);
        assertThat(stock(b)).isEqualTo(4);
        assertThat(status(1)).isEqualTo("DEDUCTED");
        assertThat(items(1)).hasSize(2);
        assertThat(items(1)).extracting(row -> ((Number) row.get("variant_id")).longValue(),
                        row -> ((Number) row.get("quantity")).intValue())
                .containsExactlyInAnyOrder(tuple(a, 2), tuple(b, 1));
    }

    @Test
    void 하나라도_부족하면_아무것도_빼지_않고_부족한_옵션을_알려_준다() {
        long a = option("M", 10);
        long b = option("L", 5);

        ReserveOutcome outcome = service.reserve(1, List.of(new ReserveLine(a, 2), new ReserveLine(b, 9)));

        assertThat(outcome.reserved()).isFalse();
        assertThat(outcome.shortVariantIds()).containsExactly(b);
        assertThat(stock(a)).isEqualTo(10);
        assertThat(stock(b)).isEqualTo(5);
        assertThat(status(1)).isEqualTo("OUT_OF_STOCK");
        assertThat(items(1)).isEmpty();
    }

    @Test
    void 없는_옵션은_부족한_것으로_본다() {
        long a = option("M", 10);

        ReserveOutcome outcome = service.reserve(1, List.of(new ReserveLine(a, 1), new ReserveLine(MISSING_VARIANT, 1)));

        assertThat(outcome.reserved()).isFalse();
        assertThat(outcome.shortVariantIds()).containsExactly(MISSING_VARIANT);
        assertThat(stock(a)).isEqualTo(10);
    }

    @Test
    void 같은_주문의_차감이_두_번_와도_한_번만_뺀다() {
        long a = option("M", 10);

        ReserveOutcome first = service.reserve(1, List.of(new ReserveLine(a, 2)));
        ReserveOutcome second = service.reserve(1, List.of(new ReserveLine(a, 2)));

        assertThat(first.reserved()).isTrue();
        assertThat(second.reserved()).isTrue();
        assertThat(stock(a)).isEqualTo(8);
    }

    @Test
    void 남은_재고_하나를_두_주문이_동시에_빼면_한_주문만_성공한다() throws Exception {
        long a = option("M", 1);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<ReserveOutcome>> results = List.of(1L, 2L).stream()
                    .map(orderId -> pool.submit(() -> {
                        start.await();
                        return service.reserve(orderId, List.of(new ReserveLine(a, 1)));
                    }))
                    .toList();
            start.countDown();
            for (Future<ReserveOutcome> result : results) {
                result.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(stock(a)).isZero();
        assertThat(List.of(status(1), status(2))).containsExactlyInAnyOrder("DEDUCTED", "OUT_OF_STOCK");
    }

    @Test
    void 차감한_주문을_복구하면_재고가_돌아오고_두_번째_복구는_변화가_없다() {
        long a = option("M", 10);
        long b = option("L", 5);
        service.reserve(1, List.of(new ReserveLine(a, 2), new ReserveLine(b, 1)));

        service.restore(1);
        assertThat(stock(a)).isEqualTo(10);
        assertThat(stock(b)).isEqualTo(5);
        assertThat(status(1)).isEqualTo("RESTORED");

        service.restore(1);
        assertThat(stock(a)).isEqualTo(10);
        assertThat(stock(b)).isEqualTo(5);
        assertThat(status(1)).isEqualTo("RESTORED");
    }

    @Test
    void 재고_부족이었던_주문은_복구해도_변화가_없다() {
        long a = option("M", 10);
        long b = option("L", 5);
        service.reserve(1, List.of(new ReserveLine(a, 2), new ReserveLine(b, 9)));

        service.restore(1);

        assertThat(stock(a)).isEqualTo(10);
        assertThat(stock(b)).isEqualTo(5);
        assertThat(status(1)).isEqualTo("OUT_OF_STOCK");
    }

    @Test
    void 복구가_차감보다_먼저_오면_뒤늦은_차감은_하지_않는다() {
        long a = option("M", 10);

        service.restore(1);
        assertThat(status(1)).isEqualTo("CANCELLED_BEFORE_DEDUCT");

        ReserveOutcome outcome = service.reserve(1, List.of(new ReserveLine(a, 1)));

        assertThat(outcome.reserved()).isFalse();
        assertThat(stock(a)).isEqualTo(10);
        assertThat(status(1)).isEqualTo("CANCELLED_BEFORE_DEDUCT");
    }

    @Test
    void 복구한_주문의_차감이_다시_와도_재고는_그대로다() {
        long a = option("M", 10);
        long b = option("L", 5);
        service.reserve(1, List.of(new ReserveLine(a, 2), new ReserveLine(b, 1)));
        service.restore(1);

        ReserveOutcome outcome = service.reserve(1, List.of(new ReserveLine(a, 2)));

        assertThat(outcome.reserved()).isTrue();
        assertThat(stock(a)).isEqualTo(10);
        assertThat(stock(b)).isEqualTo(5);
        assertThat(status(1)).isEqualTo("RESTORED");
    }
}
