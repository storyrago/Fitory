package com.fitory.product.insight;

import com.fitory.product.domain.BusinessTime;
import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.Season;
import com.fitory.product.insight.DiscountReason.BrokenSizes;
import com.fitory.product.insight.DiscountReason.LongDiscount;
import com.fitory.product.insight.DiscountReason.OffSeason;
import com.fitory.product.insight.DiscountReason.Overstock;
import com.fitory.product.insight.ProductInsightSnapshot.SizeStock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * (오늘, 상품 상태)로 할인 사유 목록을 만드는 순수 계산. DB와 시계를 모른다.
 * 사유는 사실과 수치만 담고, 판매사가 왜 할인했는지는 판단하지 않는다.
 */
@Component
public class DiscountReasonCalculator {

    private static final String FREE = "FREE";

    private final InsightProperties props;

    public DiscountReasonCalculator(InsightProperties props) {
        this.props = props;
    }

    /** 판매 중이고 할인 중이고 한 사이즈라도 재고가 있을 때만 사유를 본다. */
    public boolean evaluable(ProductInsightSnapshot s) {
        return s.status() == ProductStatus.ON_SALE && s.discountRate() > 0
                && s.sizes().stream().anyMatch(size -> size.quantity() > 0);
    }

    /** 표시 순서: 시즌 지남, 재고 정리, 사이즈 빠짐, 상시 할인. */
    public List<DiscountReason> reasons(LocalDate today, ProductInsightSnapshot s) {
        if (!evaluable(s)) {
            return List.of();
        }
        List<DiscountReason> reasons = new ArrayList<>();
        offSeason(today, s).ifPresent(reasons::add);
        overstock(today, s).ifPresent(reasons::add);
        brokenSizes(s).ifPresent(reasons::add);
        longDiscount(today, s).ifPresent(reasons::add);
        return reasons;
    }

    /** 이번 달이 상품 계절에 없고, 출시 뒤에 상품 계절 중 하나가 끝난 적이 있다. 출시 전에 끝난 계절은 세지 않는다. */
    Optional<DiscountReason> offSeason(LocalDate today, ProductInsightSnapshot s) {
        Season current = Season.of(today.getMonth());
        if (s.seasons().isEmpty() || s.seasons().contains(current)) {
            return Optional.empty();
        }
        boolean endedAfterLaunch = s.seasons().stream()
                .map(season -> SeasonCalendar.lastEndBefore(season, today))
                .anyMatch(end -> !end.isBefore(s.launchDate()));
        return endedAfterLaunch
                ? Optional.of(new OffSeason(s.seasons().stream().sorted().toList(), current))
                : Optional.empty();
    }

    /** FREE를 뺀 사이즈가 기준 개수 이상이고, 가운데 하나 이상이 품절이고, 첫·끝 중 하나 이상에 재고가 있다. */
    Optional<DiscountReason> brokenSizes(ProductInsightSnapshot s) {
        List<SizeStock> sizes = s.sizes().stream().filter(size -> !FREE.equals(size.label())).toList();
        if (sizes.size() < props.brokenSizes().minSizes()) {
            return Optional.empty();
        }
        boolean edgeAvailable = sizes.getFirst().quantity() > 0 || sizes.getLast().quantity() > 0;
        boolean middleSoldOut = sizes.subList(1, sizes.size() - 1).stream().anyMatch(size -> size.quantity() == 0);
        if (!edgeAvailable || !middleSoldOut) {
            return Optional.empty();
        }
        return Optional.of(new BrokenSizes(
                sizes.stream().filter(size -> size.quantity() == 0).map(SizeStock::label).toList(),
                sizes.stream().filter(size -> size.quantity() > 0).map(SizeStock::label).toList()));
    }

    /**
     * 출시 뒤 기준 일수가 지났고 재고가 기준 이상인데, 판매 집계 기간의 판매 속도로 비교 일수 안에 다 팔지 못한다.
     * 정수로 비교한다: 재고 × 집계 일수 > 비교 일수 × 판매량. 판매가 0이면 바로 해당한다.
     */
    Optional<DiscountReason> overstock(LocalDate today, ProductInsightSnapshot s) {
        InsightProperties.Overstock p = props.overstock();
        long age = ChronoUnit.DAYS.between(s.launchDate(), today);
        int stock = s.sizes().stream().mapToInt(SizeStock::quantity).sum();
        if (age < p.minAgeDays() || stock < p.minStock()) {
            return Optional.empty();
        }
        Compare compare = compareDays(today, s.seasons());
        int sold = s.recentSales();
        if (sold > 0 && (long) stock * p.salesWindowDays() <= (long) compare.days() * sold) {
            return Optional.empty();
        }
        Integer daysOfSupply = sold == 0 ? null : (int) ((long) stock * p.salesWindowDays() / sold);
        return Optional.of(new Overstock(stock, sold, daysOfSupply, compare.days(), compare.season()));
    }

    private record Compare(int days, Season season) {}

    /**
     * 지금 계절부터 이어지는 상품 계절이 끝날 때까지 남은 날(오늘 포함). 가을·겨울 상품을 10월에 보면 겨울 끝까지다.
     * 사계절 상품이거나 지금이 상품 계절이 아니면 기본 비교 일수를 쓴다.
     */
    private Compare compareDays(LocalDate today, Set<Season> seasons) {
        Season current = Season.of(today.getMonth());
        if (seasons.size() == Season.values().length || !seasons.contains(current)) {
            return new Compare(props.overstock().defaultCompareDays(), null);
        }
        LocalDate end = SeasonCalendar.endOfSeason(today);
        Season last = current;
        // 사계절이 아니므로 언젠가 상품 계절이 아닌 계절을 만나 멈춘다
        while (seasons.contains(last.next())) {
            last = last.next();
            end = SeasonCalendar.endOfSeason(end.plusDays(1));
        }
        return new Compare((int) ChronoUnit.DAYS.between(today, end) + 1, last);
    }

    /**
     * L = min(창 일수, 이력 일수). L이 최소 이력보다 짧으면 보지 않는다.
     * 최근 L일 중 정가일(하루 중 한 번이라도 할인율 0이었던 날)이 정가일 기준 × L / 창 일수보다 적으면 상시 할인이다.
     * 정수로 비교한다: 정가일 × 창 일수 < 정가일 기준 × L.
     */
    Optional<DiscountReason> longDiscount(LocalDate today, ProductInsightSnapshot s) {
        InsightProperties.LongDiscount p = props.longDiscount();
        if (s.history().isEmpty()) {
            return Optional.empty();
        }
        long historyDays = ChronoUnit.DAYS.between(BusinessTime.date(s.history().getFirst().from()), today) + 1;
        int window = (int) Math.min(p.windowDays(), historyDays);
        if (window < p.minHistoryDays()) {
            return Optional.empty();
        }
        LocalDate start = today.minusDays(window - 1);
        Set<LocalDate> fullPriceDays = new HashSet<>();
        for (PricePeriod period : s.history()) {
            if (period.discountRate() != 0) {
                continue;
            }
            LocalDate from = max(BusinessTime.date(period.from()), start);
            // [from, to)라서 to 시각 직전이 속한 날까지 센다
            LocalDate to = period.to() == null ? today : min(BusinessTime.date(period.to().minusNanos(1)), today);
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                fullPriceDays.add(d);
            }
        }
        int full = fullPriceDays.size();
        if ((long) full * p.windowDays() >= (long) p.fullPriceDays() * window) {
            return Optional.empty();
        }
        return Optional.of(new LongDiscount(window, full));
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }
}
