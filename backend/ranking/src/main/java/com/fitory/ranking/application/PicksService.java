package com.fitory.ranking.application;

import com.fitory.ranking.application.product.ProductCard;
import com.fitory.ranking.domain.ActivityRepository;
import com.fitory.ranking.domain.BusinessTime;
import com.fitory.ranking.domain.ProductStatRepository;
import com.fitory.ranking.domain.PurchaseRepository;
import com.fitory.ranking.domain.RatingBaseline;
import com.fitory.ranking.domain.SubTypes;
import com.fitory.ranking.domain.picks.PicksPlanner;
import com.fitory.ranking.domain.picks.PicksPlanner.PicksPlan;
import com.fitory.ranking.domain.picks.PicksPlanner.PlannedSection;
import com.fitory.ranking.domain.picks.SubTypeActivity;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;

/** "이건 어때요?"(설계서 5.2~5.6, 7.6). 회원 번호가 없거나 기록이 없으면 대체 구역이다. */
@Service
public class PicksService {

    private final ProductStatRepository stats;
    private final ActivityRepository activities;
    private final PurchaseRepository purchases;
    private final ProductCards cards;
    private final RankingProperties props;
    private final Clock clock;

    public PicksService(ProductStatRepository stats, ActivityRepository activities, PurchaseRepository purchases,
                        ProductCards cards, RankingProperties props, Clock clock) {
        this.stats = stats;
        this.activities = activities;
        this.purchases = purchases;
        this.cards = cards;
        this.props = props;
        this.clock = clock;
    }

    public PicksView picks(Long memberId) {
        RatingBaseline baseline = stats.baseline().orElseThrow(() -> new ApiException(ErrorCode.RANKING_NOT_READY));
        LocalDate today = BusinessTime.today(clock);
        List<SubTypeActivity> activity = memberId == null
                ? List.of()
                : activities.activity(memberId, today.minusDays(props.windowDays() - 1));
        Set<Long> purchased = memberId == null ? Set.of() : purchases.activeProductIds(memberId);

        PicksPlan plan = PicksPlanner.plan(stats.findAll(), baseline, activity, purchased, today,
                props.picks().rules());
        List<Long> ids = plan.sections().stream()
                .flatMap(s -> s.picks().stream())
                .map(p -> p.stat().productId())
                .toList();
        Map<Long, ProductCard> found = cards.fetch(ids);

        List<PickSectionView> sections = plan.sections().stream()
                .map(s -> toView(s, found))
                .filter(v -> !v.items().isEmpty())
                .toList();
        return new PicksView(plan.personalized(), sections);
    }

    private static PickSectionView toView(PlannedSection section, Map<Long, ProductCard> found) {
        SubTypes.SubType subType = SubTypes.of(section.subType()).orElseThrow();
        List<PickItemView> items = section.picks().stream()
                .map(p -> {
                    ProductCard card = found.get(p.stat().productId());
                    return card == null ? null
                            : new PickItemView(card, p.stat().averageRating(), p.stat().reviewCount(), p.isNew());
                })
                .filter(Objects::nonNull)
                .toList();
        return new PickSectionView(subType.code(), subType.name(), subType.category().name(),
                section.reason().name(), items);
    }
}
