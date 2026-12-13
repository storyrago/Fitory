package com.fitory.ranking.domain.picks;

import com.fitory.ranking.domain.CommonProducts;
import com.fitory.ranking.domain.ProductStat;
import com.fitory.ranking.domain.RatingBaseline;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** 구역 하나를 채운다(설계서 5.3~5.5). */
public final class SectionFiller {

    private SectionFiller() {}

    /**
     * 한 세부 유형의 상품에서 흔한 상품과 이미 산 상품을 빼고,
     * 신상품(출시 newProductDays일 이내, 후기 0개)을 출시일 최신순으로 최대 maxNewSlots개 앞에 두고,
     * 남은 자리를 보정 평점 내림차순(같으면 판매량 오름차순, 번호 오름차순)으로 채운다. 후보가 모자라면 모자란 채로 둔다.
     */
    public static List<Pick> fill(List<ProductStat> subTypeStats, Set<Long> purchased, RatingBaseline baseline,
                                  int slots, LocalDate today, PickRules rules) {
        Set<Long> common = CommonProducts.of(subTypeStats, rules.commonSalesShare());
        List<ProductStat> candidates = subTypeStats.stream()
                .filter(s -> !common.contains(s.productId()) && !purchased.contains(s.productId()))
                .toList();

        LocalDate newSince = today.minusDays(rules.newProductDays() - 1);
        List<ProductStat> fresh = candidates.stream()
                .filter(s -> s.reviewCount() == 0 && !s.launchedAt().isBefore(newSince))
                .sorted(Comparator.comparing(ProductStat::launchedAt).reversed()
                        .thenComparingLong(ProductStat::productId))
                .limit(Math.min(rules.maxNewSlots(), slots))
                .toList();
        Set<Long> freshIds = fresh.stream().map(ProductStat::productId).collect(Collectors.toSet());

        Comparator<ProductStat> byRating = Comparator.comparingDouble(baseline::adjusted).reversed()
                .thenComparingInt(ProductStat::sales30d)
                .thenComparingLong(ProductStat::productId);
        List<ProductStat> rest = candidates.stream()
                .filter(s -> !freshIds.contains(s.productId()))
                .sorted(byRating)
                .limit(slots - fresh.size())
                .toList();

        List<Pick> picks = new ArrayList<>();
        fresh.forEach(s -> picks.add(new Pick(s, true)));
        rest.forEach(s -> picks.add(new Pick(s, false)));
        return picks;
    }
}
