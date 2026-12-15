package com.fitory.ranking.domain.picks;

import com.fitory.ranking.domain.Category;
import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.RatingBaseline;
import com.fitory.ranking.domain.SubTypes;
import com.fitory.ranking.domain.picks.InterestRanking.Interest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** "이건 어때요?"에 넣을 구역과 상품을 정한다. 카드는 붙이지 않는다. */
public final class PicksPlanner {

    public enum Reason { VIEWED, POPULAR_CATEGORY }

    public record PlannedSection(String subType, Reason reason, List<Pick> picks) {
    }

    public record PicksPlan(boolean personalized, List<PlannedSection> sections) {
    }

    private PicksPlanner() {}

    /**
     * 관심 세부 유형이 있으면 그 구역들(VIEWED), 없으면 카테고리마다 판매량 합이 가장 큰 세부 유형 구역(POPULAR_CATEGORY, 설계서 5.6).
     * 대체 구역은 이미 산 상품을 빼지 않는다. 상품이 하나도 없는 구역은 뺀다.
     */
    public static PicksPlan plan(List<ProductStat> all, RatingBaseline baseline, List<SubTypeActivity> activity,
                                 Set<Long> purchased, LocalDate today, PickRules rules) {
        Map<String, List<ProductStat>> bySubType = all.stream().collect(Collectors.groupingBy(ProductStat::subType));
        List<Interest> interests = InterestRanking.top(activity, rules.purchaseWeight(), rules.wishWeight(),
                rules.maxSections());
        if (!interests.isEmpty()) {
            List<String> subTypes = interests.stream().map(Interest::subType).toList();
            List<Integer> scores = interests.stream().map(Interest::score).toList();
            return new PicksPlan(true, sections(subTypes, scores, Reason.VIEWED, bySubType, purchased, baseline,
                    today, rules));
        }
        List<String> popular = popularSubTypes(all);
        List<Integer> equal = Collections.nCopies(popular.size(), 1);
        return new PicksPlan(false, sections(popular, equal, Reason.POPULAR_CATEGORY, bySubType, Set.of(), baseline,
                today, rules));
    }

    private static List<PlannedSection> sections(List<String> subTypes, List<Integer> scores, Reason reason,
                                                 Map<String, List<ProductStat>> bySubType, Set<Long> purchased,
                                                 RatingBaseline baseline, LocalDate today, PickRules rules) {
        List<Integer> slots = SlotAllocator.allocate(scores, rules.totalSlots(), rules.minSlotsPerSection());
        List<PlannedSection> sections = new ArrayList<>();
        for (int i = 0; i < subTypes.size(); i++) {
            List<Pick> picks = SectionFiller.fill(bySubType.getOrDefault(subTypes.get(i), List.of()), purchased,
                    baseline, slots.get(i), today, rules);
            if (!picks.isEmpty()) {
                sections.add(new PlannedSection(subTypes.get(i), reason, picks));
            }
        }
        return sections;
    }

    /** 상의, 아우터, 하의 순서로 카테고리마다 판매량 합이 가장 큰 세부 유형. 같으면 코드 표 순서. 상품이 없는 카테고리는 뺀다. */
    private static List<String> popularSubTypes(List<ProductStat> all) {
        List<String> result = new ArrayList<>();
        for (Category category : Category.values()) {
            Map<String, Integer> sales = all.stream()
                    .filter(s -> s.category() == category)
                    .collect(Collectors.groupingBy(ProductStat::subType, Collectors.summingInt(ProductStat::sales30d)));
            Optional<String> best = sales.entrySet().stream()
                    .min(Comparator.comparingInt((Map.Entry<String, Integer> e) -> -e.getValue())
                            .thenComparingInt(e -> SubTypes.sortOrder(e.getKey())))
                    .map(Map.Entry::getKey);
            best.ifPresent(result::add);
        }
        return result;
    }
}
