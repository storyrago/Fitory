package com.fitory.product.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitory.product.domain.DailySalesRepository;
import com.fitory.product.domain.StockRepository;
import com.fitory.product.domain.StockReservationRepository;
import com.fitory.product.domain.StockRestorationRepository;
import com.fitory.product.support.IntegrationTest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class DailySalesRecordingTest extends IntegrationTest {

    /** UTC 15:30은 서울 시간으로 다음 날 00:30이다. 판매일은 서울 날짜(12월 12일)여야 한다. */
    private static final Instant DEC_12_KST = Instant.parse("2026-12-11T15:30:00Z");
    private static final Instant DEC_13_KST = Instant.parse("2026-12-13T03:00:00Z");

    @Autowired StockRepository stocks;
    @Autowired StockReservationRepository reservations;
    @Autowired StockRestorationRepository restorations;
    @Autowired DailySalesRepository sales;
    @Autowired TransactionTemplate tx;

    private long a;
    private long b;

    @BeforeEach
    void setUp() {
        long productId = product(brand("브랜드"), "TOP", "SHIRT", "셔츠", 39900, 0, "ON_SALE", "2026-01-01T00:00:00Z");
        a = variant(productId, "M", 1, 10, Map.of());
        b = variant(productId, "L", 2, 10, Map.of());
    }

    /** 시각을 고정하려고 직접 만든 서비스라 @Transactional이 걸리지 않는다. 부르는 쪽이 트랜잭션을 연다. */
    private StockReservationService serviceAt(Instant now) {
        return new StockReservationService(stocks, reservations, restorations, sales, Clock.fixed(now, ZoneOffset.UTC));
    }

    private Integer sold(long variantId, String date) {
        return jdbc.sql("SELECT quantity FROM variant_daily_sales WHERE variant_id = ? AND sale_date = ?::date")
                .params(variantId, date).query(Integer.class).optional().orElse(null);
    }

    @Test
    void 차감하면_서울_날짜의_판매량에_더한다() {
        tx.executeWithoutResult(status -> serviceAt(DEC_12_KST).reserve(1, List.of(new ReserveLine(a, 2), new ReserveLine(b, 1), new ReserveLine(a, 1))));
        tx.executeWithoutResult(status -> serviceAt(DEC_12_KST).reserve(2, List.of(new ReserveLine(a, 4))));

        assertThat(sold(a, "2026-12-12")).isEqualTo(7);
        assertThat(sold(b, "2026-12-12")).isEqualTo(1);
        assertThat(sold(a, "2026-12-11")).isNull();
    }

    @Test
    void 같은_주문의_차감이_다시_와도_한_번만_더한다() {
        tx.executeWithoutResult(status -> serviceAt(DEC_12_KST).reserve(1, List.of(new ReserveLine(a, 2))));
        tx.executeWithoutResult(status -> serviceAt(DEC_12_KST).reserve(1, List.of(new ReserveLine(a, 2))));

        assertThat(sold(a, "2026-12-12")).isEqualTo(2);
    }

    @Test
    void 재고가_부족해_차감하지_못하면_더하지_않는다() {
        tx.executeWithoutResult(status -> serviceAt(DEC_12_KST).reserve(1, List.of(new ReserveLine(a, 11))));

        assertThat(sold(a, "2026-12-12")).isNull();
    }

    @Test
    void 주문_전체를_되돌리면_차감한_날짜에서_뺀다() {
        tx.executeWithoutResult(status -> serviceAt(DEC_12_KST).reserve(1, List.of(new ReserveLine(a, 3))));

        tx.executeWithoutResult(status -> serviceAt(DEC_13_KST).restore(1));
        tx.executeWithoutResult(status -> serviceAt(DEC_13_KST).restore(1));

        assertThat(sold(a, "2026-12-12")).isZero();
        assertThat(sold(a, "2026-12-13")).isNull();
    }

    @Test
    void 취소_건만큼_되돌리면_차감한_날짜에서_빼고_0_밑으로_내려가지_않는다() {
        tx.executeWithoutResult(status -> serviceAt(DEC_12_KST).reserve(1, List.of(new ReserveLine(a, 3), new ReserveLine(b, 2))));
        // 다른 경로로 판매량이 줄어든 경우에도 음수가 되지 않는다
        jdbc.sql("UPDATE variant_daily_sales SET quantity = 1 WHERE variant_id = ?").param(b).update();

        tx.executeWithoutResult(status -> serviceAt(DEC_13_KST).restoreForCancellation(100, 1, List.of(new ReserveLine(a, 1), new ReserveLine(b, 2))));

        assertThat(sold(a, "2026-12-12")).isEqualTo(2);
        assertThat(sold(b, "2026-12-12")).isZero();
    }
}
