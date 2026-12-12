package com.fitory.product.insight;

import com.fitory.product.domain.ProductStatus;
import com.fitory.product.domain.Season;
import com.fitory.product.insight.DiscountReason.BrokenSizes;
import com.fitory.product.insight.DiscountReason.OffSeason;
import com.fitory.product.insight.ProductInsightSnapshot.SizeStock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
        brokenSizes(s).ifPresent(reasons::add);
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
}
