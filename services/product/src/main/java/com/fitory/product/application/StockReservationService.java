package com.fitory.product.application;

import com.fitory.product.domain.ReservationStatus;
import com.fitory.product.domain.ReservedLine;
import com.fitory.product.domain.Stock;
import com.fitory.product.domain.StockRepository;
import com.fitory.product.domain.StockReservation;
import com.fitory.product.domain.StockReservationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 주문의 재고 차감과 복구. 같은 주문에 대해 여러 번 불려도 결과가 같다(Temporal이 액티비티를 다시 실행할 수 있다).
 * 판단 기준은 주문별 기록(stock_reservations) 한 행이다.
 */
@Service
public class StockReservationService {

    private final StockRepository stocks;
    private final StockReservationRepository reservations;
    private final Clock clock;

    public StockReservationService(StockRepository stocks, StockReservationRepository reservations, Clock clock) {
        this.stocks = stocks;
        this.reservations = reservations;
        this.clock = clock;
    }

    /** 모든 품목을 뺄 수 있을 때만 전부 뺀다. 하나라도 부족하면 아무것도 빼지 않는다. */
    @Transactional
    public ReserveOutcome reserve(long orderId, List<ReserveLine> lines) {
        Optional<StockReservation> existing = reservations.findById(orderId);
        if (existing.isPresent()) {
            return ReserveOutcome.of(existing.get());
        }
        // 같은 옵션이 두 줄로 와도 합쳐서 한 번에 판단한다. 번호 순으로 정렬해 잠금 순서를 맞춘다
        Map<Long, Integer> wanted = lines.stream()
                .collect(Collectors.toMap(ReserveLine::variantId, ReserveLine::quantity, Integer::sum, TreeMap::new));
        Map<Long, Stock> locked = stocks.lockAll(wanted.keySet()).stream()
                .collect(Collectors.toMap(Stock::getVariantId, Function.identity()));
        List<Long> shortIds = wanted.entrySet().stream()
                .filter(e -> !locked.containsKey(e.getKey()) || !locked.get(e.getKey()).canDeduct(e.getValue()))
                .map(Map.Entry::getKey)
                .toList();

        Instant now = clock.instant();
        ReservationStatus status = shortIds.isEmpty() ? ReservationStatus.DEDUCTED : ReservationStatus.OUT_OF_STOCK;
        if (reservations.insertIfAbsent(orderId, status.name(), now) == 0) {
            // 재고를 잠그는 사이에 같은 주문의 복구가 먼저 기록되었다
            return ReserveOutcome.of(reservations.findById(orderId).orElseThrow());
        }
        if (!shortIds.isEmpty()) {
            return ReserveOutcome.outOfStock(shortIds);
        }
        wanted.forEach((variantId, quantity) -> locked.get(variantId).deduct(quantity));
        reservations.findById(orderId).orElseThrow()
                .addLines(wanted.entrySet().stream().map(e -> new ReservedLine(e.getKey(), e.getValue())).toList());
        return ReserveOutcome.success();
    }

    /** 차감한 주문만 되돌린다. 차감 기록이 없으면 "먼저 도착"으로 기록해 뒤늦은 차감을 막는다. */
    @Transactional
    public void restore(long orderId) {
        Instant now = clock.instant();
        if (reservations.insertIfAbsent(orderId, ReservationStatus.CANCELLED_BEFORE_DEDUCT.name(), now) == 1) {
            return;
        }
        StockReservation reservation = reservations.findForUpdate(orderId).orElseThrow();
        if (!reservation.needsRestore()) {
            return;
        }
        Map<Long, Stock> locked = stocks.lockAll(reservation.getLines().stream().map(ReservedLine::getVariantId).toList())
                .stream().collect(Collectors.toMap(Stock::getVariantId, Function.identity()));
        reservation.getLines().forEach(line -> locked.get(line.getVariantId()).restore(line.getQuantity()));
        reservation.markRestored(now);
    }
}
